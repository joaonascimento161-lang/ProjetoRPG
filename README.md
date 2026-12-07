# Projeto RPG em Java

RPG de fantasia feito em **Java e Swing**, com combate por turnos, classes com habilidades próprias e progressão de personagem. Você pode jogar pela interface gráfica ou pelo terminal.

> **Status: projeto incompleto.** A versão atual é jogável, mas ainda não é a versão final.

![Tela de combate na Floresta, com barras de vida e mana, histórico e botões de ação](docs/combate.png)

## Prévia instalável para Windows

A edição **Rotas do Reino** tem interface em uma janela só, mapa interativo e instalador com Java incluso. Consulte [como instalar e gerar o executável](docs/windows.md). O guia abaixo ainda abre a versão original.

## Como jogar no IntelliJ IDEA

1. Clone o repositório ou baixe o ZIP em **Code → Download ZIP** e extraia o conteúdo.

   ```bash
   git clone https://github.com/joaonascimento161-lang/ProjetoRPG.git
   ```

2. No IntelliJ IDEA, vá em **File → Open** e abra a pasta `ProjetoRPG`, que contém `.idea` e `src`.
3. Em **File → Project Structure → Project**, selecione um **JDK 25**. Se ele não estiver instalado, use **Download JDK**.
4. Abra `src/Main.java` e clique no ▶ ao lado de `main`. No painel **Run**, digite **2** e pressione **Enter** para abrir a interface. Digite **1** se preferir jogar pelo terminal.
5. Na interface, escolha **Novo jogo → Guerreiro → Floresta** para testar o primeiro combate.

O projeto usa a biblioteca padrão do Java. Não é preciso instalar Maven, Gradle ou configurar um banco de dados.

## O que o jogo implementa

- **Classes e combate:** escolha uma classe, ataque, use habilidades especiais e gerencie vida, mana e itens durante o turno.
- **Progressão:** ganhe experiência e ouro nas batalhas, suba de nível e libere novas áreas.
- **Inventário e loja:** use poções e compre ou equipe armas e armaduras.
- **Salvamento local:** use **Salvar e sair** na interface e **Continuar** no menu. O progresso fica em `save.txt`, no diretório de execução.

## Como o código está organizado

| Pasta | Responsabilidade |
| --- | --- |
| `src/interfaces` | Telas Swing: menu, combate, status, inventário e loja |
| `src/Areas`, `src/inimigos` e `src/personagens` | Áreas, inimigos e classes jogáveis |
| `src/itens` e `src/sistema` | Itens, equipamentos e regras de jogo |
| `src/save` | Leitura e gravação do progresso em arquivo |
| `resources` | Recursos visuais do jogo |

Projeto pessoal de **João Victor Fortes do Nascimento**, criado para praticar programação orientada a objetos em Java, interfaces gráficas e persistência em arquivo.
