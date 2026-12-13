import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Space Shooter - a simple 2D arcade game using Java Swing.
 *
 * Controls: Arrow keys / WASD to move, SPACE to shoot, P to pause, R to restart.
 * Power-ups (dropped by enemies): T = triple shot, S = shield, + = extra life.
 * Run with:  java SpaceShooter.java
 */
public class SpaceShooter {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Space Shooter");
            GamePanel panel = new GamePanel();
            frame.add(panel);
            frame.pack();
            frame.setResizable(false);
            frame.setLocationRelativeTo(null);
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setVisible(true);
            panel.requestFocusInWindow();
        });
    }
}

/* ---------------------------------------------------------------
 * Game objects
 * ------------------------------------------------------------- */

/** Base class: anything with a position, size and "dead" flag. */
abstract class Entity {
    double x, y;
    int width, height;
    boolean dead = false;

    Entity(double x, double y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    Rectangle bounds() {
        return new Rectangle((int) x, (int) y, width, height);
    }

    abstract void update();

    abstract void draw(Graphics2D g);
}

class Player extends Entity {
    static final int SPEED = 5;
    static final int SHOOT_COOLDOWN = 10; // frames between shots
    int cooldown = 0;
    int invincible = 0; // frames of invincibility after being hit
    int tripleTimer = 0; // frames of triple-shot remaining
    boolean shield = false;

    Player(double x, double y) {
        super(x, y, 40, 40);
    }

    void move(int dx, int dy, int panelW, int panelH) {
        x = Math.max(0, Math.min(panelW - width, x + dx * SPEED));
        y = Math.max(panelH / 3, Math.min(panelH - height - 10, y + dy * SPEED));
    }

    boolean canShoot() {
        return cooldown == 0;
    }

    List<Bullet> shoot() {
        cooldown = SHOOT_COOLDOWN;
        List<Bullet> shots = new ArrayList<>();
        double cx = x + width / 2.0 - 2;
        shots.add(new Bullet(cx, y - 10, 0, -9, true));
        if (tripleTimer > 0) {
            shots.add(new Bullet(cx, y - 6, -2.5, -9, true));
            shots.add(new Bullet(cx, y - 6, 2.5, -9, true));
        }
        return shots;
    }

    @Override
    void update() {
        if (cooldown > 0) cooldown--;
        if (invincible > 0) invincible--;
        if (tripleTimer > 0) tripleTimer--;
    }

    @Override
    void draw(Graphics2D g) {
        // Blink while invincible
        if (invincible > 0 && (invincible / 5) % 2 == 0) return;

        int cx = (int) x + width / 2;
        int top = (int) y;
        int bottom = (int) y + height;

        // Engine flame
        g.setColor(new Color(255, 140, 0));
        g.fillPolygon(new int[]{cx - 6, cx + 6, cx}, new int[]{bottom - 4, bottom - 4, bottom + 10}, 3);

        // Body
        g.setColor(new Color(80, 200, 255));
        g.fillPolygon(
                new int[]{cx, (int) x + width, cx, (int) x},
                new int[]{top, bottom, bottom - 10, bottom}, 4);

        // Cockpit
        g.setColor(Color.WHITE);
        g.fillOval(cx - 4, top + 14, 8, 10);

        // Shield bubble
        if (shield) {
            g.setColor(new Color(80, 255, 160, 70));
            g.fillOval(cx - 30, top - 8, 60, 60);
            g.setColor(new Color(80, 255, 160));
            g.setStroke(new BasicStroke(2f));
            g.drawOval(cx - 30, top - 8, 60, 60);
        }
    }
}

class Bullet extends Entity {
    final double speed;
    final double vx;
    final boolean fromPlayer;

    Bullet(double x, double y, double speed, boolean fromPlayer) {
        this(x, y, 0, speed, fromPlayer);
    }

    Bullet(double x, double y, double vx, double speed, boolean fromPlayer) {
        super(x, y, 4, 14);
        this.vx = vx;
        this.speed = speed;
        this.fromPlayer = fromPlayer;
    }

    @Override
    void update() {
        x += vx;
        y += speed;
        if (y < -height || y > 800 || x < -10 || x > 700) dead = true;
    }

    @Override
    void draw(Graphics2D g) {
        g.setColor(fromPlayer ? new Color(255, 240, 80) : new Color(255, 80, 80));
        g.fillRoundRect((int) x, (int) y, width, height, 4, 4);
    }
}

class Enemy extends Entity {
    final double speedY;
    final double startX;
    final double swayAmplitude;
    final double swaySpeed;
    double age = 0;
    int hp;
    int shootTimer;

    Enemy(double x, double y, double speedY, int hp, Random rng) {
        super(x, y, 36, 32);
        this.startX = x;
        this.speedY = speedY;
        this.hp = hp;
        this.swayAmplitude = 20 + rng.nextInt(50);
        this.swaySpeed = 0.02 + rng.nextDouble() * 0.04;
        this.shootTimer = 60 + rng.nextInt(120);
    }

    @Override
    void update() {
        age++;
        y += speedY;
        x = startX + Math.sin(age * swaySpeed) * swayAmplitude; // side-to-side movement
        shootTimer--;
    }

    boolean readyToShoot() {
        return shootTimer <= 0;
    }

    Bullet shoot(Random rng) {
        shootTimer = 90 + rng.nextInt(120);
        return new Bullet(x + width / 2.0 - 2, y + height, 5, false);
    }

    @Override
    void draw(Graphics2D g) {
        int px = (int) x, py = (int) y;
        g.setColor(hp > 1 ? new Color(200, 60, 200) : new Color(230, 70, 70));
        g.fillPolygon(
                new int[]{px, px + width, px + width / 2},
                new int[]{py, py, py + height}, 3);
        g.setColor(new Color(255, 220, 220));
        g.fillOval(px + width / 2 - 5, py + 6, 10, 10);
    }
}

class PowerUp extends Entity {
    enum Type {TRIPLE, SHIELD, LIFE}

    final Type type;
    double age = 0;

    PowerUp(double cx, double cy, Type type) {
        super(cx - 12, cy - 12, 24, 24);
        this.type = type;
    }

    @Override
    void update() {
        age++;
        y += 2;
        if (y > 800) dead = true;
    }

    @Override
    void draw(Graphics2D g) {
        Color c;
        String label;
        switch (type) {
            case TRIPLE -> { c = new Color(255, 190, 40); label = "T"; }
            case SHIELD -> { c = new Color(80, 255, 160); label = "S"; }
            default -> { c = new Color(255, 100, 140); label = "+"; }
        }
        int pulse = (int) (Math.sin(age * 0.15) * 3);
        g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 90));
        g.fillOval((int) x - 4 - pulse, (int) y - 4 - pulse, width + 8 + pulse * 2, height + 8 + pulse * 2);
        g.setColor(c);
        g.fillOval((int) x, (int) y, width, height);
        g.setColor(Color.BLACK);
        g.setFont(new Font("SansSerif", Font.BOLD, 16));
        int w = g.getFontMetrics().stringWidth(label);
        g.drawString(label, (int) x + (width - w) / 2, (int) y + 17);
    }
}

class Explosion extends Entity {
    int life = 18;

    Explosion(double cx, double cy) {
        super(cx - 5, cy - 5, 10, 10);
    }

    @Override
    void update() {
        life--;
        if (life <= 0) dead = true;
    }

    @Override
    void draw(Graphics2D g) {
        float alpha = Math.max(0f, life / 18f);
        int r = (18 - life) * 2 + 6;
        g.setColor(new Color(1f, 0.6f, 0.1f, alpha));
        g.fillOval((int) x + 5 - r / 2, (int) y + 5 - r / 2, r, r);
        g.setColor(new Color(1f, 1f, 0.6f, alpha));
        g.fillOval((int) x + 5 - r / 4, (int) y + 5 - r / 4, r / 2, r / 2);
    }
}

class Star {
    double x, y, speed;
    int size;

    Star(Random rng, int w, int h) {
        x = rng.nextInt(w);
        y = rng.nextInt(h);
        speed = 0.5 + rng.nextDouble() * 2.5;
        size = speed > 2 ? 3 : (speed > 1.2 ? 2 : 1);
    }

    void update(int w, int h, Random rng) {
        y += speed;
        if (y > h) {
            y = 0;
            x = rng.nextInt(w);
        }
    }
}

/* ---------------------------------------------------------------
 * Game panel: game loop, input, collisions, rendering
 * ------------------------------------------------------------- */

class GamePanel extends JPanel implements ActionListener, KeyListener {
    static final int WIDTH = 600;
    static final int HEIGHT = 700;

    private final Random rng = new Random();
    private final Timer timer = new Timer(16, this); // ~60 FPS

    private Player player;
    private final List<Bullet> bullets = new ArrayList<>();
    private final List<Enemy> enemies = new ArrayList<>();
    private final List<Explosion> explosions = new ArrayList<>();
    private final List<PowerUp> powerUps = new ArrayList<>();
    private final List<Star> stars = new ArrayList<>();

    private boolean left, right, up, down, firing;
    private int score, lives, level, spawnTimer, highScore;
    private boolean gameOver, paused;

    GamePanel() {
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setBackground(new Color(8, 8, 25));
        setFocusable(true);
        addKeyListener(this);

        for (int i = 0; i < 80; i++) stars.add(new Star(rng, WIDTH, HEIGHT));

        resetGame();
        timer.start();
    }

    private void resetGame() {
        player = new Player(WIDTH / 2.0 - 20, HEIGHT - 80);
        bullets.clear();
        enemies.clear();
        explosions.clear();
        powerUps.clear();
        paused = false;
        score = 0;
        lives = 3;
        level = 1;
        spawnTimer = 30;
        gameOver = false;
    }

    /* ----- Game loop ----- */

    @Override
    public void actionPerformed(ActionEvent e) {
        for (Star s : stars) s.update(WIDTH, HEIGHT, rng);
        if (!gameOver && !paused) update();
        repaint();
    }

    private void update() {
        // Player movement and shooting
        int dx = (right ? 1 : 0) - (left ? 1 : 0);
        int dy = (down ? 1 : 0) - (up ? 1 : 0);
        player.move(dx, dy, WIDTH, HEIGHT);
        player.update();
        if (firing && player.canShoot()) bullets.addAll(player.shoot());

        // Spawn enemies (faster as the level goes up)
        if (--spawnTimer <= 0) {
            spawnEnemy();
            spawnTimer = Math.max(15, 60 - level * 5);
        }

        // Update everything
        bullets.forEach(Bullet::update);
        enemies.forEach(Enemy::update);
        explosions.forEach(Explosion::update);

        // Enemies shoot back
        List<Bullet> newBullets = new ArrayList<>();
        for (Enemy en : enemies) {
            if (en.readyToShoot() && en.y > 0 && en.y < HEIGHT / 2.0) {
                newBullets.add(en.shoot(rng));
            }
        }
        bullets.addAll(newBullets);

        checkCollisions();

        // Power-ups fall and can be collected
        powerUps.forEach(PowerUp::update);
        for (PowerUp pu : powerUps) {
            if (!pu.dead && pu.bounds().intersects(player.bounds())) {
                pu.dead = true;
                applyPowerUp(pu.type);
            }
        }
        powerUps.removeIf(pu -> pu.dead);

        // Remove anything that's flagged dead or has left the screen
        enemies.removeIf(en -> en.y > HEIGHT);
        bullets.removeIf(b -> b.dead);
        enemies.removeIf(en -> en.dead);
        explosions.removeIf(ex -> ex.dead);

        level = score / 150 + 1;

        if (lives <= 0) {
            gameOver = true;
            highScore = Math.max(highScore, score);
        }
    }

    private void spawnEnemy() {
        double x = 40 + rng.nextInt(WIDTH - 120);
        double speed = 1.2 + rng.nextDouble() * 0.6 + level * 0.15;
        int hp = rng.nextInt(10) < Math.min(level, 5) ? 2 : 1; // tougher enemies at higher levels
        enemies.add(new Enemy(x, -40, speed, hp, rng));
    }

    private void checkCollisions() {
        Rectangle playerBox = player.bounds();
        playerBox.grow(-6, -6); // slightly forgiving hitbox

        for (Bullet b : bullets) {
            if (b.dead) continue;

            if (b.fromPlayer) {
                for (Enemy en : enemies) {
                    if (!en.dead && b.bounds().intersects(en.bounds())) {
                        b.dead = true;
                        en.hp--;
                        if (en.hp <= 0) {
                            en.dead = true;
                            score += 10;
                            explosions.add(new Explosion(en.x + en.width / 2.0, en.y + en.height / 2.0));
                            maybeDropPowerUp(en.x + en.width / 2.0, en.y + en.height / 2.0);
                        }
                        break;
                    }
                }
            } else if (player.invincible == 0 && b.bounds().intersects(playerBox)) {
                b.dead = true;
                hitPlayer();
            }
        }

        // Enemy rams the player
        for (Enemy en : enemies) {
            if (!en.dead && player.invincible == 0 && en.bounds().intersects(playerBox)) {
                en.dead = true;
                explosions.add(new Explosion(en.x + en.width / 2.0, en.y + en.height / 2.0));
                hitPlayer();
            }
        }
    }

    private void maybeDropPowerUp(double cx, double cy) {
        if (rng.nextInt(100) >= 14) return; // 14% drop chance
        int roll = rng.nextInt(10);
        PowerUp.Type type = roll < 5 ? PowerUp.Type.TRIPLE : (roll < 8 ? PowerUp.Type.SHIELD : PowerUp.Type.LIFE);
        powerUps.add(new PowerUp(cx, cy, type));
    }

    private void applyPowerUp(PowerUp.Type type) {
        switch (type) {
            case TRIPLE -> player.tripleTimer = 60 * 8; // 8 seconds
            case SHIELD -> player.shield = true;
            case LIFE -> lives = Math.min(5, lives + 1);
        }
        score += 5;
    }

    private void hitPlayer() {
        if (player.shield) { // shield absorbs one hit
            player.shield = false;
            player.invincible = 45;
            explosions.add(new Explosion(player.x + player.width / 2.0, player.y));
            return;
        }
        lives--;
        player.invincible = 90;
        explosions.add(new Explosion(player.x + player.width / 2.0, player.y + player.height / 2.0));
    }

    /* ----- Rendering ----- */

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Stars
        for (Star s : stars) {
            int shade = 120 + (int) (s.speed * 45);
            g.setColor(new Color(Math.min(255, shade), Math.min(255, shade), 255));
            g.fillRect((int) s.x, (int) s.y, s.size, s.size);
        }

        for (Enemy en : enemies) en.draw(g);
        for (PowerUp pu : powerUps) pu.draw(g);
        for (Bullet b : bullets) b.draw(g);
        if (!gameOver) player.draw(g);
        for (Explosion ex : explosions) ex.draw(g);

        drawHud(g);
        if (gameOver) drawGameOver(g);
    }

    private void drawHud(Graphics2D g) {
        g.setColor(Color.WHITE);
        g.setFont(new Font("Monospaced", Font.BOLD, 18));
        g.drawString("Score: " + score, 12, 24);
        g.drawString("Level: " + level, WIDTH / 2 - 40, 24);

        g.setColor(new Color(255, 90, 90));
        g.drawString("Lives: " + "\u2665 ".repeat(Math.max(0, lives)), WIDTH - 140, 24);

        // Active power-up status
        g.setFont(new Font("Monospaced", Font.BOLD, 14));
        int sy = HEIGHT - 12;
        if (player.tripleTimer > 0) {
            g.setColor(new Color(255, 190, 40));
            g.drawString(String.format("TRIPLE SHOT %.1fs", player.tripleTimer / 60.0), 12, sy);
            sy -= 20;
        }
        if (player.shield) {
            g.setColor(new Color(80, 255, 160));
            g.drawString("SHIELD READY", 12, sy);
        }

        if (paused) {
            g.setColor(new Color(0, 0, 0, 150));
            g.fillRect(0, 0, WIDTH, HEIGHT);
            g.setColor(Color.WHITE);
            g.setFont(new Font("SansSerif", Font.BOLD, 44));
            centerText(g, "PAUSED", HEIGHT / 2);
            g.setFont(new Font("SansSerif", Font.PLAIN, 20));
            centerText(g, "Press P to resume", HEIGHT / 2 + 36);
        }
    }

    private void drawGameOver(Graphics2D g) {
        g.setColor(new Color(0, 0, 0, 170));
        g.fillRect(0, 0, WIDTH, HEIGHT);

        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 48));
        centerText(g, "GAME OVER", HEIGHT / 2 - 30);

        g.setFont(new Font("SansSerif", Font.PLAIN, 22));
        centerText(g, "Score: " + score + "   High score: " + highScore, HEIGHT / 2 + 15);
        centerText(g, "Press R to restart", HEIGHT / 2 + 55);
    }

    private void centerText(Graphics2D g, String text, int y) {
        int w = g.getFontMetrics().stringWidth(text);
        g.drawString(text, (WIDTH - w) / 2, y);
    }

    /* ----- Input ----- */

    @Override
    public void keyPressed(KeyEvent e) {
        setKey(e.getKeyCode(), true);
        if (e.getKeyCode() == KeyEvent.VK_R && gameOver) resetGame();
        if (e.getKeyCode() == KeyEvent.VK_P && !gameOver) paused = !paused;
    }

    @Override
    public void keyReleased(KeyEvent e) {
        setKey(e.getKeyCode(), false);
    }

    @Override
    public void keyTyped(KeyEvent e) {
    }

    private void setKey(int code, boolean pressed) {
        switch (code) {
            case KeyEvent.VK_LEFT, KeyEvent.VK_A -> left = pressed;
            case KeyEvent.VK_RIGHT, KeyEvent.VK_D -> right = pressed;
            case KeyEvent.VK_UP, KeyEvent.VK_W -> up = pressed;
            case KeyEvent.VK_DOWN, KeyEvent.VK_S -> down = pressed;
            case KeyEvent.VK_SPACE -> firing = pressed;
            default -> {
            }
        }
    }
}