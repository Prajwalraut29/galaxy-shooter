import java.awt.BorderLayout;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JPanel;

public class GameFrame extends JFrame {
    public GameFrame(){
        setTitle("Galaxy Shooter");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);

        GamePanel gamePanel = new GamePanel();
        JPanel content = new JPanel(new BorderLayout());
        content.add(gamePanel,BorderLayout.CENTER);

        JButton blasButton = new JButton("Blast");
        blasButton.setFocusable(false);
        blasButton.addActionListener(e -> gamePanel.blast());
        content.add(blasButton ,BorderLayout.SOUTH);

        setContentPane(content);
        pack();
        setLocationRelativeTo(null);
        setVisible(true);
    }
}
