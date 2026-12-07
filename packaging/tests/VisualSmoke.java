package desktop;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;
import javax.swing.*;

public class VisualSmoke {
  static BufferedImage draw(JComponent component) {
    var image = new BufferedImage(1160,720,BufferedImage.TYPE_INT_RGB);
    var g = image.createGraphics();
    try { component.paint(g); } finally { g.dispose(); }
    return image;
  }
  static void click(JComponent c, int x, int y) {
    c.dispatchEvent(new MouseEvent(c,MouseEvent.MOUSE_PRESSED,0,0,x,y,1,false,MouseEvent.BUTTON1));
  }
  public static void main(String[] args) throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      try {
        var temp = Files.createTempDirectory("rpg-visual-");
        try {
          var jogo = new GameSession(temp.resolve("save.txt"));
          var ui = new WindowsGame.Jogo(jogo,null);
          ui.setSize(1160,720);
          ImageIO.write(draw(ui),"png",Path.of(args[0],"inicio.png").toFile());
          click(ui,170,500); draw(ui);
          click(ui,135,278);
          if(jogo.jogador == null) throw new AssertionError("Classe não abriu");
          ImageIO.write(draw(ui),"png",Path.of(args[0],"mapa.png").toFile());
          click(ui,259,372);
          if(jogo.fase != GameSession.Fase.COMBATE) throw new AssertionError("Mapa não abriu combate");
          draw(ui);
          click(ui,709,626);
          if(jogo.inimigo.getVida()>=jogo.inimigo.getVidaMax()) throw new AssertionError("Controle não atacou");
          ImageIO.write(draw(ui),"png",Path.of(args[0],"combate.png").toFile());
          click(ui,1030,626); draw(ui);
          click(ui,1056,136); draw(ui);
          System.out.println("PASS: render do menu, classe, mapa, combate e inventário");
        } finally { Files.deleteIfExists(temp); }
      } catch (Exception ex) { throw new RuntimeException(ex); }
    });
  }
}
