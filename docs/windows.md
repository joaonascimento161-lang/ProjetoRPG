# Rotas do Reino · prévia para Windows

Versão experimental do ProjetoRPG com janela única, mapa interativo, seleção de classe, combate com cenário, inventário e mercador. O modo original continua disponível em `src/Main.java`; o ponto de entrada desta edição é `src/desktop/WindowsGame.java`.

## Instalar e jogar

1. Rode `ProjetoRPG-Setup-x64.exe` no **Windows x64**. O instalador é por usuário e já inclui o Java.
2. Abra **Projeto RPG → Rotas do Reino** no menu Iniciar.
3. Escolha **Nova jornada**, selecione sua classe e clique no marcador **Floresta** do mapa. Depois de jogar, use **Salvar** no mapa.

Atalhos: **1** ataca no combate, **2** usa a habilidade, **I** abre o inventário, **S** salva no mapa e **Esc** fecha o painel.

O save fica em `%LOCALAPPDATA%\ProjetoRPG\save.txt` e é preservado ao desinstalar. Para aproveitar um save antigo, faça uma cópia dele nesse caminho com o jogo fechado. Esta edição é um protótipo: nem todos os sistemas do modo original estão disponíveis na nova interface. O instalador não tem assinatura digital.

## Gerar o instalador a partir do código

Em um Windows x64, instale o **JDK 25** e o **NSIS 3**. Configure `JAVA_HOME` e indique o caminho do `makensis.exe` se ele não estiver no PATH:

```powershell
.\packaging\build-windows.ps1 -MakeNsis 'C:\Program Files (x86)\NSIS\makensis.exe'
```

O executável será criado em `build\ProjetoRPG-Setup-x64.exe`. O script compila o jogo, testa artes/loja/save/combate, gera o runtime Java e empacota a instalação. As licenças do runtime ficam na subpasta `runtime\legal`.

Para rodar a versão nova no IntelliJ sem instalar, abra `src/desktop/WindowsGame.java` e execute `main` com o JDK 25. A pasta `resources` deve estar marcada como **Resources Root**.
