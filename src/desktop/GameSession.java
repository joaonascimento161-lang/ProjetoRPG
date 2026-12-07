package desktop;

import Areas.*;
import inimigos.Inimigo;
import itens.*;
import personagens.*;
import save.SaveManager;
import sistema.GameData;
import sistema.XPSystem;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

final class GameSession {
    record Classe(String nome, String perfil, Supplier<Personagem> criar) {}
    record Regiao(String nome, int nivel, String arte, int x, int y, Supplier<Inimigo> encontrar) {}
    record Oferta(String nome, String detalhe, int preco, Supplier<Item> criar) {}

    static final List<Classe> CLASSES = List.of(
        new Classe("Guerreiro", "Resistência e poder físico", Guerreiro::new),
        new Classe("Mago", "Ataques movidos a mana", Mago::new),
        new Classe("Arqueiro", "Precisão à distância", Arqueiro::new),
        new Classe("Paladino", "Defesa e cura", Paladino::new),
        new Classe("Assassino", "Agilidade e críticos", Assassino::new),
        new Classe("Berserker", "Dano alto, pouca defesa", Berserker::new),
        new Classe("Curandeiro", "Cura e resistência", Curandeiro::new)
    );

    static final List<Regiao> REGIOES = List.of(
        new Regiao("Floresta", 1, "FundoFloresta.jpg", 259, 372, () -> new Floresta().generateEnemie()),
        new Regiao("Ruínas", 3, "FundoRuinas.jpg", 410, 331, () -> new Ruinas().generateEnemie()),
        new Regiao("Caverna", 5, "FundoCaverna.jpg", 501, 414, () -> new Caverna().generateEnemie()),
        new Regiao("Castelo Sombrio", 8, "FundoCastelo.jpg", 631, 297, () -> new CasteloSombrio().generateEnemie()),
        new Regiao("Covil do Dragão", 10, "FundoCovil.jpg", 740, 392, () -> new CovilDragao().generateEnemie()),
        new Regiao("Vulcão", 10, "FundoVulcao.jpg", 836, 284, () -> new Vulcao().generateEnemie()),
        new Regiao("Alpes Suíços", 15, "FundoAlpes.jpg", 565, 212, () -> new AlpesSuicos().generateEnemie()),
        new Regiao("Mansão Mafia", 20, "FundoMafia.jpg", 319, 216, () -> new MansaoMafia().generateEnemie()),
        new Regiao("Mar Elétrico", 35, "FundoKjoule.png", 850, 479, () -> new MarEletrico().generateEnemie())
    );

    static final List<Oferta> OFERTAS = List.of(
        new Oferta("Poção de Vida", "Recupera vida", 20, PocaoVida::new),
        new Oferta("Poção de Mana", "Recupera mana", 25, PocaoMana::new),
        new Oferta("Espada de Ferro", "Equipamento de ataque", 100, () -> ItemFactory.criar("Espada de Ferro")),
        new Oferta("Armadura de Couro", "Equipamento de defesa", 150, () -> ItemFactory.criar("Armadura de Couro"))
    );

    enum Fase { EXPLORANDO, COMBATE, VITORIA, DERROTA }

    private final Path arquivo;
    private final ArrayDeque<String> diario = new ArrayDeque<>();
    Personagem jogador;
    Inimigo inimigo;
    Regiao regiao;
    Fase fase = Fase.EXPLORANDO;

    GameSession(Path arquivo) { this.arquivo = arquivo; }

    static Path pastaDoJogo() {
        String appData = System.getenv("LOCALAPPDATA");
        if (appData != null && !appData.isBlank()) return Path.of(appData, "ProjetoRPG");
        return Path.of(System.getProperty("user.home"), ".projetorpg");
    }

    boolean temSave() { return Files.isRegularFile(arquivo); }

    void salvar() throws IOException {
        if (jogador == null || fase == Fase.COMBATE || jogador.getVida() <= 0)
            throw new IOException("O progresso só pode ser salvo fora do combate.");
        SaveManager.salvarEm(arquivo, jogador, GameData.isDeusDesbloqueado());
    }

    boolean carregar() {
        if (!temSave()) return false;
        try {
            Personagem salvo = SaveManager.carregarDe(arquivo);
            if (salvo == null || !salvo.estaVivo()) return false;
            jogador = salvo;
            limparCena();
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    void novo(Classe classe) {
        jogador = classe.criar.get();
        GameData.resetar();
        limparCena();
    }

    private void limparCena() {
        inimigo = null;
        regiao = null;
        fase = Fase.EXPLORANDO;
        diario.clear();
    }

    boolean entrar(Regiao destino) {
        if (jogador == null || !jogador.estaVivo() || fase != Fase.EXPLORANDO
                || jogador.getNivel() < destino.nivel()) return false;
        regiao = destino;
        inimigo = destino.encontrar().get();
        diario.clear();
        narrar(inimigo.getNome() + " apareceu!");
        fase = Fase.COMBATE;
        return true;
    }

    void agir(boolean habilidade) {
        if (fase != Fase.COMBATE) return;
        if (habilidade && jogador.getMana() <= 0) {
            narrar("Mana insuficiente.");
            return;
        }
        int antes = inimigo.getVida();
        if (habilidade) jogador.usarHab(inimigo); else jogador.atacar(inimigo);
        int dano = Math.max(0, antes - inimigo.getVida());
        narrar(habilidade
              ? (dano > 0 ? "Habilidade especial: " + dano + " de dano." : "Habilidade especial usada.")
              : "Você atacou: " + dano + " de dano.");
        responder();
    }

    void usar(int indice) {
        if (jogador == null || (fase != Fase.EXPLORANDO && fase != Fase.COMBATE)) return;
        Item item = jogador.getInventario().getItem(indice);
        if (item == null) return;
        Item anterior = item instanceof Arma ? jogador.getArmaEquipada()
            : item instanceof Armadura ? jogador.getArmaduraEquipada() : null;
        item.usar(jogador);
        jogador.getInventario().removerItem(indice);
        if (anterior != null) jogador.getInventario().adicionarItem(anterior);
        narrar((item instanceof Equipamento ? "Equipado: " : "Usado: ") + item.getNome() + ".");
        if (fase == Fase.COMBATE) responder();
    }

    boolean comprar(Oferta oferta) {
        if (jogador == null || fase != Fase.EXPLORANDO) return false;
        Item item = oferta.criar().get();
        if (item == null || !jogador.gastarOuro(oferta.preco())) return false;
        jogador.getInventario().adicionarItem(item);
        return true;
    }

    private void responder() {
        if (!inimigo.estaVivo()) {
            int nivelAnterior = jogador.getNivel();
            int xp = inimigo.getRecompensaXP(), ouro = inimigo.getRecompensaOuro();
            XPSystem.ganharXP(jogador, xp);
            jogador.adicionarOuro(ouro);
            narrar("Vitória! +" + xp + " XP e +" + ouro + " ouro.");
            if (jogador.getNivel() > nivelAnterior) narrar("Nível " + jogador.getNivel() + " alcançado.");
            Item drop = inimigo.gerarDrop();
            if (drop != null) {
                jogador.getInventario().adicionarItem(drop);
                narrar("Encontrado: " + drop.getNome());
            }
            fase = Fase.VITORIA;
            return;
        }
        int antes = jogador.getVida();
        inimigo.realizarTurno(jogador);
        narrar(inimigo.getNome() + " reagiu: " + (antes - jogador.getVida()) + " de dano.");
        if (!jogador.estaVivo()) {
            narrar("A expedição terminou.");
            fase = Fase.DERROTA;
        }
    }

    void voltar() {
        if (fase == Fase.VITORIA) limparCena();
    }

    void narrar(String texto) {
        if (diario.size() == 5) diario.removeFirst();
        diario.addLast(texto);
    }

    List<String> diario() { return List.copyOf(diario); }

    static Classe classeDeus() { return new Classe("Deus", "Classe divina desbloqueada", Deus::new); }
}
