package desktop;

import itens.Equipamento;
import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class WindowsGame {
    private static final Color GOLD = new Color(232, 183, 105);
    private static final Color IVORY = new Color(246, 235, 213);
    private static final Color MUTED = new Color(187, 190, 190);
    private static final Color DARK = new Color(12, 17, 19);
    private static final Color GREEN = new Color(102, 167, 122);
    private static final Color RED = new Color(194, 91, 78);
    private static final int W = 1160, H = 720;
    private enum Tela { INICIO, CLASSE, MAPA, LUTA }
    private enum Aba { NENHUMA, BOLSA, LOJA }

    private WindowsGame() {}

    public static void main(String[] args) {
        if (args.length == 1 && args[0].equals("--self-test")) {
            verificar();
            return;
        }
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Projeto RPG · Rotas do Reino");
            frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
            Jogo jogo = new Jogo(new GameSession(GameSession.pastaDoJogo().resolve("save.txt")), frame);
            frame.setContentPane(jogo);
            frame.addWindowListener(new WindowAdapter() {
                @Override public void windowClosing(WindowEvent e) { jogo.sair(); }
            });
            frame.pack();
            frame.setMinimumSize(new Dimension(800, 525));
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }

    static BufferedImage carregarArte(String nome) {
        try (InputStream arquivo = WindowsGame.class.getResourceAsStream("/Image/" + nome)) {
            return arquivo == null ? null : ImageIO.read(arquivo);
        } catch (IOException e) {
            return null;
        }
    }

    private static void verificar() {
        for (String nome : List.of("map.jpg", "FundoFloresta.jpg", "madeira.jpg"))
            if (carregarArte(nome) == null) throw new IllegalStateException("Arte ausente: " + nome);
        for (var regiao : GameSession.REGIOES)
            if (carregarArte(regiao.arte()) == null) throw new IllegalStateException("Arte ausente: " + regiao.arte());
        try {
            Path tmp = Files.createTempDirectory("projetorpg-test");
            Path arquivo = tmp.resolve("save.txt");
            try {
                GameSession jogo = new GameSession(arquivo);
                jogo.novo(GameSession.CLASSES.get(0));
                jogo.jogador.adicionarOuro(25);
                if (!jogo.comprar(GameSession.OFERTAS.get(0))) throw new AssertionError("Falha ao comprar");
                jogo.salvar();
                GameSession carregado = new GameSession(arquivo);
                if (!carregado.carregar() || carregado.jogador.getOuro() != 5 ||
                        carregado.jogador.getInventario().getItens().size() != 1)
                    throw new AssertionError("Save, ouro ou inventário não restaurado");
                if (carregado.entrar(GameSession.REGIOES.get(1))) throw new AssertionError("Área bloqueada abriu");
                var regiao = GameSession.REGIOES.get(0);
                if (!carregado.entrar(new GameSession.Regiao(regiao.nome(), 1, regiao.arte(), 0, 0, inimigos.Goblin::new)))
                    throw new AssertionError("Floresta não abriu");
                carregado.agir(false);
                if (carregado.inimigo.getVida() >= carregado.inimigo.getVidaMax()) throw new AssertionError("Ataque não causou dano");
                try { carregado.salvar(); throw new AssertionError("Save durante a batalha"); }
                catch (IOException esperado) { /* save protegido */ }
                for (int i = 0; i < 20 && carregado.fase == GameSession.Fase.COMBATE; i++) carregado.agir(false);
                if (carregado.fase != GameSession.Fase.VITORIA) throw new AssertionError("Combate não terminou em vitória");
                carregado.voltar();
                carregado.salvar();
            } finally {
                Files.deleteIfExists(arquivo);
                Files.deleteIfExists(tmp);
            }
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        System.out.println("PASS: artes, classe, loja, save, carga, bloqueio de área e combate.");
    }

    static final class Jogo extends JPanel {
        private record Alvo(Shape forma, Runnable acao) {}
        private final JFrame frame;
        private final GameSession jogo;
        private final Map<String, BufferedImage> artes = new HashMap<>();
        private final List<Alvo> alvos = new ArrayList<>();
        private Tela tela = Tela.INICIO;
        private Aba aba = Aba.NENHUMA;
        private int pagina;
        private String aviso = "";
        private double zoom = 1, margemX, margemY;
        private Point cursor = new Point(-100, -100);

        Jogo(GameSession jogo, JFrame frame) {
            this.jogo = jogo;
            this.frame = frame;
            setPreferredSize(new Dimension(W, H));
            setBackground(DARK);
            getAccessibleContext().setAccessibleName("Projeto RPG · Rotas do Reino");
            MouseAdapter mouse = new MouseAdapter() {
                @Override public void mouseMoved(MouseEvent e) { cursor = ponto(e); repaint(); }
                @Override public void mouseExited(MouseEvent e) { cursor = new Point(-100, -100); repaint(); }
                @Override public void mousePressed(MouseEvent e) {
                    if (!SwingUtilities.isLeftMouseButton(e)) return;
                    var pt = ponto(e);
                    for (int i = alvos.size() - 1; i >= 0; i--) {
                        Alvo alvo = alvos.get(i);
                        if (alvo.forma().contains(pt)) {
                            alvo.acao().run();
                            repaint();
                            break;
                        }
                    }
                }
            };
            addMouseListener(mouse);
            addMouseMotionListener(mouse);
            tecla("ESCAPE", () -> {
                if (aba != Aba.NENHUMA) abrir(Aba.NENHUMA);
                else if (tela == Tela.CLASSE) tela = Tela.INICIO;
                else if (tela == Tela.LUTA && jogo.fase == GameSession.Fase.VITORIA) mapa();
            });
            tecla("1", () -> {
                if (aba != Aba.NENHUMA) return;
                if (tela == Tela.MAPA) explorar(GameSession.REGIOES.get(0));
                else if (tela == Tela.LUTA && jogo.fase == GameSession.Fase.COMBATE) jogo.agir(false);
                else if (tela == Tela.INICIO) tela = Tela.CLASSE;
            });
            tecla("2", () -> {
                if (aba == Aba.NENHUMA && tela == Tela.LUTA) jogo.agir(true);
                else if (tela == Tela.INICIO && jogo.temSave()) continuar();
            });
            tecla("I", () -> {
                if (tela == Tela.MAPA || (tela == Tela.LUTA && jogo.fase == GameSession.Fase.COMBATE))
                    abrir(aba == Aba.BOLSA ? Aba.NENHUMA : Aba.BOLSA);
            });
            tecla("S", () -> { if (tela == Tela.MAPA) salvar(); });
        }

        private Point ponto(MouseEvent e) {
            return new Point((int)((e.getX() - margemX) / zoom), (int)((e.getY() - margemY) / zoom));
        }

        private void tecla(String nome, Runnable acao) {
            getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(nome), nome);
            getActionMap().put(nome, new AbstractAction() {
                @Override public void actionPerformed(ActionEvent e) { acao.run(); repaint(); }
            });
        }

        @Override protected void paintComponent(Graphics orig) {
            super.paintComponent(orig);
            Graphics2D g = (Graphics2D) orig.create();
            try {
                zoom = Math.min(getWidth() / (double) W, getHeight() / (double) H);
                margemX = (getWidth() - W * zoom) / 2;
                margemY = (getHeight() - H * zoom) / 2;
                g.translate(margemX, margemY);
                g.scale(zoom, zoom);
                g.clipRect(0, 0, W, H);
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                alvos.clear();
                switch (tela) {
                    case INICIO -> inicio(g);
                    case CLASSE -> classes(g);
                    case MAPA -> mapa(g);
                    case LUTA -> luta(g);
                }
                if (aba != Aba.NENHUMA) sobrepor(g);
                if (!aviso.isEmpty()) {
                    cartao(g, 34, 84, 440, 45, new Color(14, 24, 20, 242));
                    texto(g, aviso, 51, 113, 15, IVORY, false);
                }
            } finally { g.dispose(); }
            boolean clicavel = alvos.stream().anyMatch(a -> a.forma().contains(cursor));
            setCursor(Cursor.getPredefinedCursor(clicavel ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        }

        private void fundo(Graphics2D g, String nome, int x, int y, int w, int h) {
            BufferedImage imag = artes.computeIfAbsent(nome, WindowsGame::carregarArte);
            g.setColor(DARK);
            g.fillRect(x, y, w, h);
            if (imag != null) {
                double f = Math.max(w / (double) imag.getWidth(), h / (double) imag.getHeight());
                int iw = (int) Math.ceil(imag.getWidth() * f), ih = (int) Math.ceil(imag.getHeight() * f);
                Shape clip = g.getClip();
                g.clipRect(x, y, w, h);
                g.drawImage(imag, x + (w - iw) / 2, y + (h - ih) / 2, iw, ih, null);
                g.setClip(clip);
            }
        }

        private void inicio(Graphics2D g) {
            fundo(g, "FundoFloresta.jpg", 0, 0, W, H);
            g.setPaint(new GradientPaint(0, 0, new Color(7, 14, 15, 250), 1090, 0, new Color(9, 18, 16, 34)));
            g.fillRect(0, 0, W, H);
            g.setPaint(new GradientPaint(0, 510, new Color(5, 15, 14, 0), 0, H, new Color(5, 13, 12, 245)));
            g.fillRect(0, 0, W, H);
            texto(g, "EDIÇÃO PARA WINDOWS   /   EM DESENVOLVIMENTO", 68, 161, 14, GOLD, false);
            texto(g, "Rotas do", 59, 274, 81, IVORY, true);
            texto(g, "Reino", 59, 362, 102, IVORY, true);
            g.setColor(GOLD); g.fillRoundRect(68, 385, 98, 3, 3, 3);
            texto(g, "Explore. Enfrente o que espreita. Volte mais forte.", 69, 433, 19, MUTED, false);
            botao(g, "Nova jornada", 68, 475, 213, 53, true, true, () -> { aviso = ""; tela = Tela.CLASSE; });
            botao(g, "Continuar", 296, 475, 183, 53, false, jogo.temSave(), this::continuar);
            texto(g, "PROJETO RPG   •   JOÃO VICTOR FORTES DO NASCIMENTO", 69, 663, 13, MUTED, false);
        }

        private void classes(Graphics2D g) {
            fundo(g, "FundoFloresta.jpg", 0, 0, W, H);
            g.setColor(new Color(9, 17, 18, 218)); g.fillRect(0, 0, W, H);
            texto(g, "NOVA JORNADA", 48, 89, 14, GOLD, false);
            texto(g, "Escolha seu caminho", 47, 150, 49, IVORY, true);
            texto(g, "Cada classe tem atributos e uma habilidade especial.", 49, 184, 17, MUTED, false);
            List<GameSession.Classe> opcoes = new ArrayList<>(GameSession.CLASSES);
            if (sistema.GameData.isDeusDesbloqueado()) opcoes.add(GameSession.classeDeus());
            for (int i = 0; i < opcoes.size(); i++) {
                var classe = opcoes.get(i);
                int x = 49 + (i % 4) * 267, y = 228 + (i / 4) * 150;
                var hit = cartao(g, x, y, 244, 128, new Color(17, 28, 29, 239));
                if (hit.contains(cursor)) {
                    g.setColor(GOLD); g.draw(hit);
                }
                texto(g, String.format("%02d", i + 1), x + 18, y + 30, 13, GOLD, false);
                texto(g, classe.nome(), x + 18, y + 70, 26, IVORY, true);
                texto(g, classe.perfil(), x + 18, y + 98, 14, MUTED, false);
                alvos.add(new Alvo(hit, () -> {
                    if (jogo.temSave() && JOptionPane.showConfirmDialog(frame,
                        "O próximo salvamento substituirá sua jornada anterior. Começar uma nova?",
                        "Nova jornada", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
                    jogo.novo(classe); mapa();
                }));
            }
            botao(g, "Voltar", 49, 600, 125, 44, false, true, () -> tela = Tela.INICIO);
        }

        private void topo(Graphics2D g, String local) {
            g.setColor(new Color(10, 17, 19, 242)); g.fillRect(0, 0, W, 67);
            g.setColor(new Color(118, 94, 56)); g.drawLine(0, 67, W, 67);
            texto(g, "◆   ROTAS DO REINO", 32, 40, 17, GOLD, false);
            texto(g, local, 264, 40, 17, MUTED, false);
            if (jogo.jogador != null) {
                var p = jogo.jogador;
                texto(g, p.getNome() + "  ·  NV " + p.getNivel() + "  ·  " + p.getOuro() + " ouro", 830, 40, 16, IVORY, false);
            }
        }

        private void mapa(Graphics2D g) {
            fundo(g, "map.jpg", 0, 67, W, H - 67);
            g.setColor(new Color(10, 18, 17, 97)); g.fillRect(0, 67, W, H - 67);
            g.setPaint(new GradientPaint(0, 508, new Color(10, 18, 17, 8), 0, H, new Color(10, 18, 17, 250)));
            g.fillRect(0, 490, W, H - 490);
            topo(g, "Mapa do reino");
            texto(g, "DIÁRIO DE VIAGEM", 38, 565, 13, GOLD, false);
            texto(g, "Escolha seu destino", 37, 614, 40, IVORY, true);
            texto(g, "Comece na Floresta ou consulte o nível das próximas regiões.", 39, 654, 16, IVORY, false);
            for (var regiao : GameSession.REGIOES) pontoMapa(g, regiao);
            botao(g, "Inventário  [I]", 704, 610, 129, 47, false, true, () -> abrir(Aba.BOLSA));
            botao(g, "Loja", 846, 610, 105, 47, false, true, () -> abrir(Aba.LOJA));
            botao(g, "Salvar  [S]", 965, 610, 150, 47, true, true, this::salvar);
        }

        private void pontoMapa(Graphics2D g, GameSession.Regiao r) {
            boolean liberado = jogo.jogador.getNivel() >= r.nivel();
            int x = r.x(), y = r.y();
            String legenda = r.nome() + "  ·  " + r.nivel();
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
            int largura = g.getFontMetrics().stringWidth(legenda) + 31;
            var forma = new RoundRectangle2D.Double(x - largura / 2.0, y + 15, largura, 34, 24, 24);
            var pino = new Ellipse2D.Double(x - 14, y - 14, 28, 28);
            boolean hover = forma.contains(cursor) || pino.contains(cursor);
            g.setColor(liberado ? new Color(26, 56, 41, 245) : new Color(10, 19, 20, 225));
            g.fill(forma); g.fill(pino);
            g.setColor(liberado || hover ? GOLD : new Color(132, 141, 136));
            g.draw(pino); g.draw(forma);
            int[] xs = {x, x+5, x, x-5}, ys = {y-6, y, y+6, y};
            g.fillPolygon(xs, ys, 4);
            texto(g, legenda, x - (largura - 31) / 2, y + 37, 13, liberado ? IVORY : MUTED, false);
            alvos.add(new Alvo(forma, () -> explorar(r)));
            alvos.add(new Alvo(pino, () -> explorar(r)));
        }

        private void luta(Graphics2D g) {
            fundo(g, jogo.regiao.arte(), 0, 67, W, H - 67);
            g.setColor(new Color(10, 15, 16, 81)); g.fillRect(0, 67, W, H - 67);
            g.setPaint(new GradientPaint(0, 330, new Color(10, 15, 16, 0), 0, H, new Color(8, 15, 16, 251)));
            g.fillRect(0, 300, W, H - 300);
            topo(g, jogo.regiao.nome() + "  /  Combate");
            var p = jogo.jogador;
            cartao(g, 36, 111, 217, 143, new Color(11, 23, 24, 230));
            texto(g, "SEU PERSONAGEM", 55, 140, 12, GOLD, false);
            texto(g, p.getNome(), 54, 169, 24, IVORY, true);
            barra(g, 54, 189, 180, p.getVida(), p.getVidaMax(), GREEN, "VIDA");
            barra(g, 54, 219, 180, p.getMana(), p.getManaMax(), new Color(91, 137, 185), "MANA");

            texto(g, "ENCONTRO", 302, 132, 15, GOLD, false);
            texto(g, jogo.inimigo.getNome(), 299, 192, 46, IVORY, true);
            barra(g, 303, 214, 315, jogo.inimigo.getVida(), jogo.inimigo.getVidaMax(), RED, "VIDA INIMIGA");

            emblema(g, 873, 305);
            texto(g, "DIÁRIO DE COMBATE", 39, 478, 13, GOLD, false);
            int y = 505;
            for (String linha : jogo.diario()) {
                texto(g, linha, 42, y, 17, IVORY, false);
                y += 23;
            }

            if (jogo.fase == GameSession.Fase.COMBATE) {
                botao(g, "Atacar  [1]", 646, 601, 137, 52, true, true, () -> jogo.agir(false));
                botao(g, "Habilidade  [2]", 796, 601, 157, 52, false, true, () -> jogo.agir(true));
                botao(g, "Inventário  [I]", 966, 601, 155, 52, false, true, () -> abrir(Aba.BOLSA));
            } else if (jogo.fase == GameSession.Fase.VITORIA) {
                botao(g, "Voltar ao mapa", 924, 601, 197, 52, true, true, this::mapa);
            } else {
                botao(g, "Continuar do save", 702, 601, 200, 52, false, jogo.temSave(), this::continuar);
                botao(g, "Menu inicial", 922, 601, 199, 52, true, true, () -> tela = Tela.INICIO);
            }
        }

        private void emblema(Graphics2D g, int x, int y) {
            var halo = new Ellipse2D.Double(x - 119, y - 119, 238, 238);
            g.setColor(new Color(13, 20, 20, 176)); g.fill(halo);
            g.setColor(new Color(229, 179, 104, 175)); g.draw(halo);
            g.draw(new Ellipse2D.Double(x - 104, y - 104, 208, 208));
            Path2D p = new Path2D.Double();
            p.moveTo(x - 63, y - 54); p.lineTo(x - 28, y - 35); p.lineTo(x, y - 47);
            p.lineTo(x + 28, y - 35); p.lineTo(x + 63, y - 54); p.lineTo(x + 49, y - 4);
            p.lineTo(x + 29, y + 4); p.lineTo(x + 30, y + 32); p.lineTo(x, y + 59);
            p.lineTo(x - 30, y + 32); p.lineTo(x - 29, y + 4); p.lineTo(x - 49, y - 4); p.closePath();
            g.setPaint(new GradientPaint(x, y - 60, new Color(232, 193, 121), x, y + 61, new Color(102, 54, 43)));
            g.fill(p);
            g.setColor(new Color(24, 27, 24)); g.fillPolygon(new int[]{x-27,x-7,x-22}, new int[]{y-14,y-6,y-2}, 3);
            g.fillPolygon(new int[]{x+27,x+7,x+22}, new int[]{y-14,y-6,y-2}, 3);
            g.drawLine(x-11, y+27, x+11, y+27);
        }

        private void sobrepor(Graphics2D g) {
            alvos.clear();
            g.setColor(new Color(0, 0, 0, 137)); g.fillRect(0, 67, W, H - 67);
            cartao(g, 670, 91, 461, 594, new Color(15, 26, 28, 252));
            texto(g, aba == Aba.BOLSA ? "Inventário" : "Mercador", 704, 155, 40, IVORY, true);
            botao(g, "Fechar", 1014, 118, 86, 40, false, true, () -> abrir(Aba.NENHUMA));
            if (aba == Aba.BOLSA) {
                var itens = jogo.jogador.getInventario().getItens();
                if (itens.isEmpty()) texto(g, "Sua bolsa está vazia.", 705, 233, 17, MUTED, false);
                for (int linha = 0; linha < 6; linha++) {
                    int idx = pagina * 6 + linha;
                    if (idx >= itens.size()) break;
                    var item = itens.get(idx);
                    int y = 186 + linha * 62;
                    texto(g, item.getNome(), 705, y + 26, 16, IVORY, false);
                    botao(g, item instanceof Equipamento ? "Equipar" : "Usar", 1000, y + 3, 99, 38, false, true, () -> {
                        jogo.usar(idx);
                        pagina = Math.max(0, Math.min(pagina, (jogo.jogador.getInventario().tamanho() - 1) / 6));
                        if (tela == Tela.LUTA) abrir(Aba.NENHUMA);
                        else aviso = jogo.diario().getLast();
                    });
                }
                botao(g, "Anterior", 705, 618, 101, 40, false, pagina > 0, () -> pagina--);
                botao(g, "Próxima", 819, 618, 101, 40, false, (pagina + 1) * 6 < itens.size(), () -> pagina++);
                texto(g, "Página " + (pagina + 1), 952, 644, 15, MUTED, false);
            } else {
                texto(g, jogo.jogador.getOuro() + " ouro disponíveis", 705, 189, 16, GOLD, false);
                int y = 211;
                for (var produto : GameSession.OFERTAS) {
                    texto(g, produto.nome(), 706, y + 24, 17, IVORY, false);
                    texto(g, produto.detalhe(), 706, y + 46, 13, MUTED, false);
                    botao(g, produto.preco() + " ouro", 991, y + 8, 108, 38, false,
                        jogo.jogador.getOuro() >= produto.preco(), () -> {
                            aviso = jogo.comprar(produto) ? "Comprado: " + produto.nome() : "Não foi possível comprar.";
                        });
                    y += 81;
                }
            }
        }

        private void barra(Graphics2D g, int x, int y, int w, int valor, int max, Color cor, String nome) {
            g.setColor(new Color(25, 33, 35)); g.fillRoundRect(x, y, w, 17, 8, 8);
            g.setColor(cor); g.fillRoundRect(x, y, (int)(w * (Math.max(0, valor) / (double)Math.max(1, max))), 17, 8, 8);
            texto(g, nome + "   " + valor + " / " + max, x + 8, y + 13, 11, Color.WHITE, false);
        }

        private Shape cartao(Graphics2D g, int x, int y, int w, int h, Color cor) {
            var forma = new RoundRectangle2D.Double(x, y, w, h, 26, 26);
            g.setColor(cor); g.fill(forma);
            g.setColor(new Color(160, 129, 79, 151)); g.draw(forma);
            return forma;
        }

        private void botao(Graphics2D g, String nome, int x, int y, int w, int h,
                           boolean principal, boolean ativo, Runnable acao) {
            var forma = new RoundRectangle2D.Double(x, y, w, h, h, h);
            boolean sobre = ativo && forma.contains(cursor);
            g.setColor(principal && ativo ? (sobre ? new Color(252, 205, 136) : GOLD)
                : (sobre ? new Color(41, 63, 57) : new Color(12, 23, 25, 226)));
            g.fill(forma);
            g.setColor(ativo ? GOLD : new Color(80, 90, 87)); g.draw(forma);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
            int mid = (w - g.getFontMetrics().stringWidth(nome)) / 2;
            texto(g, nome, x + mid, y + h / 2 + 5, 15,
                 !ativo ? new Color(135, 143, 141) : principal ? DARK : IVORY, false);
            if (ativo) alvos.add(new Alvo(forma, acao));
        }

        private void texto(Graphics2D g, String s, int x, int y, int tamanho, Color c, boolean titulo) {
            g.setFont(new Font(titulo ? Font.SERIF : Font.SANS_SERIF, Font.BOLD, tamanho));
            g.setColor(c); g.drawString(s, x, y);
        }

        private void explorar(GameSession.Regiao r) {
            if (jogo.entrar(r)) { tela = Tela.LUTA; aba = Aba.NENHUMA; aviso = ""; }
            else aviso = "Essa região requer nível " + r.nivel() + ".";
        }
        private void abrir(Aba nova) { aba = nova; pagina = 0; aviso = ""; }
        private void mapa() { jogo.voltar(); tela = Tela.MAPA; abrir(Aba.NENHUMA); }
        private void salvar() {
            try { jogo.salvar(); aviso = "Progresso salvo."; }
            catch (IOException e) { aviso = "Não foi possível salvar."; }
        }
        private void continuar() {
            if (jogo.carregar()) mapa();
            else aviso = "Não foi possível carregar o progresso.";
        }
        private void sair() {
            if (tela == Tela.MAPA) {
                int escolha = JOptionPane.showConfirmDialog(frame, "Salvar o progresso antes de sair?",
                     "Sair do jogo", JOptionPane.YES_NO_CANCEL_OPTION);
                if (escolha == JOptionPane.CLOSED_OPTION || escolha == JOptionPane.CANCEL_OPTION) return;
                if (escolha == JOptionPane.YES_OPTION) {
                    try { jogo.salvar(); } catch (IOException e) {
                        JOptionPane.showMessageDialog(frame, "Não foi possível salvar. O jogo continuará aberto.");
                        return;
                    }
                }
            } else if (tela == Tela.LUTA && JOptionPane.showConfirmDialog(frame,
                    "Sair agora? O progresso desde o último save será perdido.",
                    "Sair do jogo", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
            frame.dispose();
        }
    }
}
