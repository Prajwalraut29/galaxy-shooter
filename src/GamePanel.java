import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Random;

public class GamePanel extends JPanel implements Runnable, KeyListener {
    // height widht lives all hardcoded add here
    private static final int WIDTH = 800;
    private static final int HEIGHT = 600;
    private static final int PLAYER_SPEED = 5;
    private static final int MAX_BULLETS = 4;
    private static final int SHOOT_COOLDOWN = 10;
    private static final int MAX_LIVES = 3;
    private static final int INVULNERABLE_TIME = 90;
    private static final int ENEMY_SWITCH_SECONDS = 120;

    private final Thread gamThread;
    private final ArrayList<Bullet> bullets = new ArrayList<>();
    private final ArrayList<Enemy> enemies = new ArrayList<>();
    private final ArrayList<Particle> particles = new ArrayList<>();
    private final ArrayList<BackgroundStar> stars = new ArrayList<>();
    private final ArrayList<Planet> planets = new ArrayList<>();
    private final Random random = new Random();

    private int playerX = WIDTH / 2 - 30;
    private int playerY = HEIGHT - 80;
    private int playerHeight = 50;
    private int playerWidth = 40;
    private boolean up, down, left, right, shooting;
    private int score = 0;
    private int enemySpawnTimer = 0;
    private int backgroundOffset = 0;
    private int shootCooldown = 0;
    private int lives = MAX_LIVES;
    private boolean invulnerable = false;
    private int invulnerableTimer = 0;
    private boolean gameOver = false;
    private boolean blastActive = false;
    private int blastTimer = 0;
    private int blastX;
    private int blastY;
    private boolean gameStarted = false;
    private boolean paused = false;
    private int gameFrameCounter = 0;
    private int elapsedSeconds = 0;
    private final Font uiFont = new Font("MonoSpaced", Font.BOLD, 18);

    private Thread musicThread;
    private volatile boolean musicRunning = false;

    public GamePanel() {
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setBackground(Color.BLACK);
        setFocusable(true);
        addKeyListener(this);
        createBackgroundObjects();
        gamThread = new Thread(this);
        gamThread.start();
    }

    @Override
    public void run() {
        while (true) {
            updateGame();
            repaint();
            try {
                Thread.sleep(16);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    private void createBackgroundObjects() {
        stars.clear();
        planets.clear();
        for (int i = 0; i < 120; i++) {
            stars.add(new BackgroundStar(random.nextInt(WIDTH), random.nextInt(HEIGHT), 1 + random.nextInt(3), random.nextInt(3) + 1));
        }
        for (int i = 0; i < 6; i++) {
            planets.add(new Planet(random.nextInt(WIDTH), random.nextInt(HEIGHT), 12 + random.nextInt(28), random.nextInt(3) + 1));
        }
    }

    private void startGame() {
        gameStarted = true;
        paused = false;
        gameOver = false;
        score = 0;
        lives = MAX_LIVES;
        bullets.clear();
        enemies.clear();
        particles.clear();
        playerX = WIDTH / 2 - 30;
        playerY = HEIGHT - 80;
        shootCooldown = 0;
        enemySpawnTimer = 0;
        gameFrameCounter = 0;
        elapsedSeconds = 0;
        invulnerable = false;
        invulnerableTimer = 0;
        blastActive = false;
        blastTimer = 0;
        if (!musicRunning) {
            startBackgroundMusic();
        }
    }

    private void pauseGame() {
        if (!gameStarted || gameOver) {
            return;
        }
        paused = !paused;
    }

    private void restartGame() {
        startGame();
    }

    private void updateGame() {
        if (!gameStarted) {
            updateBackground();
            return;
        }

        if (gameOver) {
            updateBackground();
            for (Iterator<Particle> it = particles.iterator(); it.hasNext();) {
                Particle p = it.next();
                p.update();
                if (p.isDead()) {
                    it.remove();
                }
            }
            return;
        }

        if (paused) {
            updateBackground();
            return;
        }

        gameFrameCounter++;
        elapsedSeconds = gameFrameCounter / 60;
        updateBackground();

        if (up) {
            playerY -= PLAYER_SPEED;
        }
        if (down) {
            playerY += PLAYER_SPEED;
        }
        if (left) {
            playerX -= PLAYER_SPEED;
        }
        if (right) {
            playerX += PLAYER_SPEED;
        }

        playerX = Math.max(0, Math.min(WIDTH - playerWidth, playerX));
        playerY = Math.max(0, Math.min(HEIGHT - playerHeight, playerY));

        if (shootCooldown > 0) {
            shootCooldown--;
        }

        if (shooting && shootCooldown == 0 && bullets.size() < MAX_BULLETS) {
            fireBullet();
            shootCooldown = SHOOT_COOLDOWN;
        }

        for (Iterator<Bullet> it = bullets.iterator(); it.hasNext();) {
            Bullet bullet = it.next();
            bullet.y -= bullet.speed;
            if (bullet.y < -10) {
                it.remove();
            }
        }

        enemySpawnTimer++;
        if (enemySpawnTimer > 40) {
            spawnEnemy();
            enemySpawnTimer = 0;
        }

        for (Iterator<Enemy> it = enemies.iterator(); it.hasNext();) {
            Enemy enemy = it.next();
            enemy.update(gameFrameCounter, WIDTH, HEIGHT);
            if (enemy.y > HEIGHT + 50) {
                it.remove();
            }
        }

        for (Iterator<Bullet> bulletIt = bullets.iterator(); bulletIt.hasNext();) {
            Bullet bullet = bulletIt.next();
            for (Iterator<Enemy> enemyIt = enemies.iterator(); enemyIt.hasNext();) {
                Enemy enemy = enemyIt.next();
                if (bullet.intersects(enemy)) {
                    spawnExplosion(enemy.x + enemy.size / 2.0, enemy.y + enemy.size / 2.0, enemy.size / 10);
                    bulletIt.remove();
                    if (enemy.takeHit()) {
                        enemyIt.remove();
                        score += 10 + enemy.type * 2;
                    }
                    break;
                }
            }
        }

        Rectangle playerRect = new Rectangle(playerX, playerY, playerWidth, playerHeight);
        for (Iterator<Enemy> it = enemies.iterator(); it.hasNext();) {
            Enemy enemy = it.next();
            Rectangle enemyRect = new Rectangle(enemy.x, enemy.y, enemy.size, enemy.size);
            if (playerRect.intersects(enemyRect) && !invulnerable) {
                spawnExplosion(playerX + playerWidth / 2.0, playerY + playerHeight / 2.0, 15);
                it.remove();
                lives--;
                invulnerable = true;
                invulnerableTimer = INVULNERABLE_TIME;
                if (lives <= 0) {
                    gameOver = true;
                    spawnExplosion(playerX + playerWidth / 2.0, playerY + playerHeight / 2.0, 40);
                }
                break;
            }
        }

        if (invulnerable) {
            invulnerableTimer--;
            if (invulnerableTimer <= 0) {
                invulnerable = false;
            }
        }

        if (blastActive) {
            blastTimer--;
            if (blastTimer <= 0) {
                blastActive = false;
            }
        }

        for (Iterator<Particle> it = particles.iterator(); it.hasNext();) {
            Particle p = it.next();
            p.update();
            if (p.isDead()) {
                it.remove();
            }
        }
    }

    private void updateBackground() {
        backgroundOffset = (backgroundOffset + 1) % HEIGHT;
        for (BackgroundStar star : stars) {
            star.y += star.speed;
            if (star.y > HEIGHT) {
                star.y = -2;
                star.x = random.nextInt(WIDTH);
            }
        }
        for (Planet planet : planets) {
            planet.y += planet.speed;
            if (planet.y > HEIGHT + 80) {
                planet.y = -80;
                planet.x = random.nextInt(WIDTH);
            }
        }
    }

    private void fireBullet() {
        bullets.add(new Bullet(playerX + playerWidth / 2 - 3, playerY));
    }

    private void spawnEnemy() {
        int size;
        int type;
        if (elapsedSeconds >= ENEMY_SWITCH_SECONDS) {
            int choice = random.nextInt(100);
            if (choice < 35) {
                type = 1;
                size = 16 + random.nextInt(12);
            } else if (choice < 70) {
                type = 2;
                size = 30 + random.nextInt(18);
            } else {
                type = 3;
                size = 18 + random.nextInt(14);
            }
        } else {
            type = 0;
            size = 20 + random.nextInt(20);
        }

        int x = random.nextInt(WIDTH - size);
        enemies.add(new Enemy(x, -size, size, type));
    }

    public void blast() {
        if (!enemies.isEmpty()) {
            score += enemies.size() * 20;
            enemies.clear();
            blastActive = true;
            blastTimer = 30;
            blastX = playerX + playerWidth / 2;
            blastY = playerY + playerHeight / 2;
            spawnExplosion(blastX, blastY, 30);
        }
    }

    private void spawnExplosion(double cx, double cy, int intensity) {
        int count = 20 + intensity * 2;
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * 2 * Math.PI;
            double speed = 1.5 + random.nextDouble() * 4.5;
            double vx = Math.cos(angle) * speed;
            double vy = Math.sin(angle) * speed - 1.5;

            Color color;
            float r = random.nextFloat();
            if (r < 0.5f) {
                color = new Color(255, 200 + random.nextInt(56), 0);
            } else if (r < 0.8f) {
                color = new Color(255, 100 + random.nextInt(100), 0);
            } else {
                color = new Color(200 + random.nextInt(56), 20, 0);
            }

            int size = 3 + random.nextInt(5);
            float life = 25 + random.nextInt(20);
            particles.add(new Particle(cx, cy, vx, vy, color, life, size));
        }
    }

    private void startBackgroundMusic() {
        musicRunning = true;
        musicThread = new Thread(() -> {
            try {
                AudioFormat format = new AudioFormat(44100, 16, 1, true, false);
                SourceDataLine line = AudioSystem.getSourceDataLine(format);
                line.open(format);
                line.start();

                byte[] buffer = new byte[4410];
                double phase = 0;
                double[] notes = {220.0, 261.63, 329.63, 392.0, 261.63, 196.0};
                int noteIndex = 0;

                while (musicRunning && !Thread.currentThread().isInterrupted()) {
                    for (int i = 0; i < buffer.length; i += 2) {
                        double freq = notes[(noteIndex / 20) % notes.length];
                        double sample = Math.sin(phase) * 0.15;
                        short value = (short) (sample * Short.MAX_VALUE);
                        buffer[i] = (byte) (value & 0xFF);
                        buffer[i + 1] = (byte) ((value >> 8) & 0xFF);
                        phase += 2 * Math.PI * freq / 44100.0;
                        if (phase > 2 * Math.PI) {
                            phase -= 2 * Math.PI;
                        }
                    }
                    line.write(buffer, 0, buffer.length);
                    noteIndex++;
                }

                line.drain();
                line.stop();
                line.close();
            } catch (Exception ignored) {
            }
        });
        musicThread.setDaemon(true);
        musicThread.start();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g.create();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setColor(Color.BLACK);
        g2d.fillRect(0, 0, WIDTH, HEIGHT);

        for (BackgroundStar star : stars) {
            g2d.setColor(new Color(220, 220, 255));
            g2d.fillOval(star.x, star.y, star.size, star.size);
        }

        for (Planet planet : planets) {
            g2d.setColor(new Color(100, 90, 140));
            g2d.fillOval(planet.x, planet.y, planet.size, planet.size);
            g2d.setColor(new Color(180, 160, 220));
            g2d.fillOval(planet.x + 6, planet.y + 4, planet.size / 3, planet.size / 3);
        }

        int cx = playerX + playerWidth / 2;
        int cy = playerY + playerHeight / 2;

        boolean drawPlayer = !invulnerable || (invulnerableTimer / 6) % 2 == 0;
        if (drawPlayer) {
            g2d.setColor(new Color(210, 40, 40));
            g2d.fillRoundRect(playerX + 8, playerY + 4, playerWidth - 16, playerHeight + 16, 16, 16);
            g2d.setColor(new Color(170, 20, 20));
            g2d.fillRoundRect(playerX + 12, playerY + 12, playerWidth - 24, playerHeight + 8, 12, 12);

            g2d.setColor(new Color(60, 170, 220));
            g2d.fillRoundRect(cx - 10, playerY + 10, 20, 12, 10, 10);
            g2d.setColor(new Color(255, 255, 255, 180));
            g2d.fillOval(cx - 6, playerY + 12, 12, 8);

            Polygon leftWing = new Polygon();
            leftWing.addPoint(playerX + 6, playerY + 18);
            leftWing.addPoint(playerX - 16, playerY + playerHeight / 2);
            leftWing.addPoint(playerX - 6, playerY + playerHeight + 6);
            leftWing.addPoint(playerX + 10, playerY + playerHeight - 4);
            g2d.setColor(new Color(245, 150, 35));
            g2d.fill(leftWing);

            Polygon rightWing = new Polygon();
            rightWing.addPoint(playerX + playerWidth - 6, playerY + 18);
            rightWing.addPoint(playerX + playerWidth + 16, playerY + playerHeight / 2);
            rightWing.addPoint(playerX + playerWidth + 6, playerY + playerHeight + 6);
            rightWing.addPoint(playerX + playerWidth - 10, playerY + playerHeight - 4);
            g2d.fill(rightWing);

            Polygon tail = new Polygon();
            tail.addPoint(cx - 6, playerY + 4);
            tail.addPoint(cx + 6, playerY + 4);
            tail.addPoint(cx + 8, playerY - 14);
            tail.addPoint(cx - 8, playerY - 14);
            g2d.setColor(new Color(255, 210, 40));
            g2d.fill(tail);

            g2d.setColor(new Color(20, 90, 180));
            g2d.fillRect(playerX + 4, playerY + playerHeight + 6, 8, 10);
            g2d.fillRect(playerX + playerWidth - 12, playerY + playerHeight + 6, 8, 10);

            g2d.setColor(new Color(255, 140, 20));
            g2d.fillRect(playerX + 6, playerY + playerHeight + 14, 4, 6);
            g2d.fillRect(playerX + playerWidth - 10, playerY + playerHeight + 14, 4, 6);
        }

        g2d.setColor(Color.YELLOW);
        for (Bullet bullet : bullets) {
            g2d.fillRect(bullet.x, bullet.y, bullet.width, bullet.height);
        }

        for (Enemy enemy : enemies) {
            int ex = enemy.x;
            int ey = enemy.y;
            int size = enemy.size;

            switch (enemy.type) {
                case 1 -> {
                    g2d.setColor(new Color(40, 200, 255));
                    g2d.fillOval(ex, ey, size, size);
                    g2d.setColor(Color.WHITE);
                    g2d.fillOval(ex + size / 3, ey + size / 4, size / 3, size / 3);
                }
                case 2 -> {
                    g2d.setColor(new Color(180, 90, 20));
                    g2d.fillRect(ex, ey, size, size);
                    g2d.setColor(new Color(255, 220, 120));
                    g2d.fillRect(ex + size / 4, ey + size / 4, size / 2, size / 2);
                }
                case 3 -> {
                    g2d.setColor(new Color(220, 80, 220));
                    g2d.fillPolygon(
                            new int[]{ex, ex + size / 2, ex + size, ex + size / 2},
                            new int[]{ey + size, ey, ey + size, ey + size},
                            4);
                }
                default -> {
                    g2d.setColor(new Color(100, 20, 20));
                    g2d.fillPolygon(
                            new int[]{ex + size / 2, ex + size, ex + size, ex + size / 2, ex, ex},
                            new int[]{ey, ey + size / 4, ey + 3 * size / 4, ey + size, ey + 3 * size / 4, ey + size / 4},
                            6);

                    g2d.setColor(new Color(200, 80, 20));
                    g2d.fillOval(ex + size / 4, ey + size / 3, size / 2, size / 3);
                }
            }
        }

        if (blastActive) {
            int radius = 20 + (30 - blastTimer) * 3;
            g2d.setColor(new Color(255, 180, 0, 120));
            g2d.fillOval(blastX - radius, blastY - radius, radius * 2, radius * 2);
            g2d.setColor(new Color(255, 100, 0, 100));
            g2d.fillOval(blastX - radius / 2, blastY - radius / 2, radius, radius);
        }

        for (Particle p : particles) {
            g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, p.alpha));
            g2d.setColor(p.color);
            g2d.fillOval((int) (p.x - p.size / 2.0), (int) (p.y - p.size / 2.0), p.size, p.size);
        }
        g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f));

        g2d.setColor(Color.WHITE);
        g2d.setFont(uiFont);
        g2d.drawString("Score: " + score, 20, 30);

        for (int i = 0; i < MAX_LIVES; i++) {
            g2d.setColor(i < lives ? new Color(255, 80, 80) : new Color(70, 70, 70));
            g2d.fillOval(WIDTH - 140 + i * 28, 16, 18, 18);
            g2d.setColor(Color.WHITE);
            g2d.drawOval(WIDTH - 140 + i * 28, 16, 18, 18);
        }

        if (!gameStarted) {
            g2d.setFont(new Font("MonoSpaced", Font.BOLD, 36));
            g2d.drawString("GALAXY SHOOTER", WIDTH / 2 - 170, HEIGHT / 2 - 40);
            g2d.setFont(new Font("MonoSpaced", Font.PLAIN, 20));
            g2d.drawString("Press S to Start", WIDTH / 2 - 100, HEIGHT / 2 + 10);
            g2d.drawString("Controls:", WIDTH / 2 - 70, HEIGHT / 2 + 45);
            g2d.drawString("A/D or Left/Right = Move", WIDTH / 2 - 140, HEIGHT / 2 + 72);
            g2d.drawString("Space = Shoot", WIDTH / 2 - 80, HEIGHT / 2 + 99);
            g2d.drawString("P = Pause   R = Restart", WIDTH / 2 - 125, HEIGHT / 2 + 126);
        } else if (paused) {
            g2d.setFont(new Font("MonoSpaced", Font.BOLD, 32));
            g2d.drawString("PAUSED", WIDTH / 2 - 70, HEIGHT / 2);
        } else if (gameOver) {
            g2d.setFont(new Font("MonoSpaced", Font.BOLD, 32));
            g2d.drawString("GAME OVER", WIDTH / 2 - 100, HEIGHT / 2);
            g2d.setFont(new Font("MonoSpaced", Font.PLAIN, 18));
            g2d.drawString("Press R to Restart", WIDTH / 2 - 110, HEIGHT / 2 + 35);
        }

        g2d.dispose();
    }

    @Override
    public void keyPressed(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_W:
            case KeyEvent.VK_UP:
                up = true;
                break;
            case KeyEvent.VK_S:
            case KeyEvent.VK_DOWN:
                if (e.getKeyCode() == KeyEvent.VK_S && !e.isShiftDown()) {
                    startGame();
                } else {
                    down = true;
                }
                break;
            case KeyEvent.VK_A:
            case KeyEvent.VK_LEFT:
                left = true;
                break;
            case KeyEvent.VK_D:
            case KeyEvent.VK_RIGHT:
                right = true;
                break;
            case KeyEvent.VK_SPACE:
                shooting = true;
                break;
            case KeyEvent.VK_P:
                pauseGame();
                break;
            case KeyEvent.VK_R:
                restartGame();
                break;
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_W:
            case KeyEvent.VK_UP:
                up = false;
                break;
            case KeyEvent.VK_S:
            case KeyEvent.VK_DOWN:
                down = false;
                break;
            case KeyEvent.VK_A:
            case KeyEvent.VK_LEFT:
                left = false;
                break;
            case KeyEvent.VK_D:
            case KeyEvent.VK_RIGHT:
                right = false;
                break;
            case KeyEvent.VK_SPACE:
                shooting = false;
                break;
        }
    }

    @Override
    public void keyTyped(KeyEvent e) {
    }

    private static class Bullet {
        int x;
        int y;
        int width = 6;
        int height = 14;
        int speed = 8;

        Bullet(int x, int y) {
            this.x = x;
            this.y = y;
        }

        boolean intersects(Enemy enemy) {
            Rectangle bulletRect = new Rectangle(x, y, width, height);
            Rectangle enemyRect = new Rectangle(enemy.x, enemy.y, enemy.size, enemy.size);
            return bulletRect.intersects(enemyRect);
        }
    }

    private static class Enemy {
        int x;
        int y;
        int size;
        int speed;
        int type;
        int hp;
        int driftDirection;
        int waveOffset;

        Enemy(int x, int y, int size, int type) {
            this.x = x;
            this.y = y;
            this.size = size;
            this.type = type;
            this.driftDirection = 1;
            this.waveOffset = new Random().nextInt(360);
            switch (type) {
                case 1 -> {
                    this.speed = 5 + new Random().nextInt(3);
                    this.hp = 1;
                }
                case 2 -> {
                    this.speed = 2;
                    this.hp = 2;
                }
                case 3 -> {
                    this.speed = 3;
                    this.hp = 1;
                }
                default -> {
                    this.speed = 2 + new Random().nextInt(2);
                    this.hp = 1;
                }
            }
        }

        void update(int frameCounter, int width, int height) {
            y += speed;
            if (type == 1) {
                x += driftDirection * 4;
                if (x <= 0 || x >= width - size) {
                    driftDirection *= -1;
                }
            } else if (type == 3) {
                x += Math.sin((frameCounter + waveOffset) * 0.15) * 2.2;
            }
        }

        boolean takeHit() {
            hp--;
            return hp <= 0;
        }
    }

    private static class BackgroundStar {
        int x;
        int y;
        int size;
        int speed;

        BackgroundStar(int x, int y, int size, int speed) {
            this.x = x;
            this.y = y;
            this.size = size;
            this.speed = speed;
        }
    }

    private static class Planet {
        int x;
        int y;
        int size;
        int speed;

        Planet(int x, int y, int size, int speed) {
            this.x = x;
            this.y = y;
            this.size = size;
            this.speed = speed;
        }
    }

    private static class Particle {
        double x, y;
        double vx, vy;
        Color color;
        float alpha;
        float life;
        float maxLife;
        int size;

        Particle(double x, double y, double vx, double vy, Color color, float life, int size) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.color = color;
            this.maxLife = life;
            this.life = life;
            this.alpha = 1.0f;
            this.size = size;
        }

        void update() {
            x += vx;
            y += vy;
            vy += 0.15;
            life--;
            alpha = Math.max(0, life / maxLife);
        }

        boolean isDead() {
            return life <= 0 || alpha <= 0;
        }
    }
}

