package se233.project2.model.boss;

import javafx.scene.image.Image;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import se233.project2.model.AnimatedSprite;
import se233.project2.model.item.Bullet;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * JavaBoss - Stage 2 boss with animation
 * - sprite sheet 2 frames
 * - bullet sprite sheet 4 frames (animated)
 * - อยู่มุมขวาบน
 */
public class JavaBoss extends Pane {
    private Rectangle hitbox;
    private Rectangle healthBar;
    private Rectangle healthBarBg;
    private AnimatedSprite sprite;
    private AnimatedSprite weaponSprite;

    private double bossX = 1100;
    private double bossY = 100;
    private double bossWidth = 200;
    private double bossHeight = 300;
    private int health;
    private int maxHealth;
    private boolean alive = true;

    // Animation
    private int animationTick = 0;
    private final int ANIMATION_SPEED = 8;

    // Shooting
    private long lastShoot = 0;
    private long shootInterval = 1_000_000_000;
    private Random random;
    private List<Bullet> bullets;
    private Image bulletSpriteImage;
    private int shotPattern = 0;

    // Sprite sheet
    private static final int SPRITE_WIDTH = 64;
    private static final int SPRITE_HEIGHT = 64;
    private static final int SPRITE_FRAMES = 2;

    private static final int HEALTH_BAR_WIDTH = 200;
    private static final int HEALTH_BAR_HEIGHT = 15;

    public JavaBoss(double x, double y, double width, double height, int maxHealth,
                    Image normalImage, Image deadImage, Image weaponImage, Image bulletSprite) {
        this.bossX = x;
        this.bossY = y;
        this.bossWidth = width;
        this.bossHeight = height;
        this.maxHealth = maxHealth;
        this.health = maxHealth;
        this.bulletSpriteImage = bulletSprite;
        this.random = new Random();
        this.bullets = new ArrayList<>();

        // Boss sprite (2 frames)
        if (normalImage != null) {
            sprite = new AnimatedSprite(
                    normalImage,
                    SPRITE_FRAMES,
                    SPRITE_FRAMES,
                    0, 0,
                    SPRITE_WIDTH,
                    SPRITE_HEIGHT,
                    SPRITE_WIDTH,
                    SPRITE_HEIGHT
            );
            sprite.setFitWidth(bossWidth);
            sprite.setFitHeight(bossHeight);
            sprite.setPreserveRatio(false);
            sprite.setSmooth(false);
            this.getChildren().add(sprite);
        }

        // Weapon sprite
        if (weaponImage != null) {
            weaponSprite = new AnimatedSprite(
                    weaponImage,
                    1, 1, 0, 0,
                    64, 64, 64, 64
            );
            weaponSprite.setFitWidth(100);
            weaponSprite.setFitHeight(100);
            weaponSprite.setTranslateX(-50);
            weaponSprite.setTranslateY(bossHeight / 2 - 50);
            this.getChildren().add(weaponSprite);
        }

        // Hitbox
        hitbox = new Rectangle(bossWidth, bossHeight);
        hitbox.setFill(Color.TRANSPARENT);

        // Health bar
        healthBarBg = new Rectangle(HEALTH_BAR_WIDTH, HEALTH_BAR_HEIGHT, Color.DARKGRAY);
        healthBarBg.setTranslateY(-25);

        healthBar = new Rectangle(HEALTH_BAR_WIDTH, HEALTH_BAR_HEIGHT, Color.ORANGE);
        healthBar.setTranslateY(-25);

        this.getChildren().addAll(hitbox, healthBarBg, healthBar);

        this.setTranslateX(bossX);
        this.setTranslateY(bossY);
    }

    public void update(long now) {
        if (!alive) return;

        // Animate sprite
        animationTick++;
        if (animationTick >= ANIMATION_SPEED) {
            animationTick = 0;
            if (sprite != null) sprite.tick();
        }

        // Shooting with patterns
        if (now - lastShoot > shootInterval) {
            shootPattern();
            lastShoot = now;
            shotPattern = random.nextInt(3);
            shootInterval = 800_000_000L + random.nextInt(700_000_000);
        }

        // Update bullets
        Iterator<Bullet> it = bullets.iterator();
        while (it.hasNext()) {
            Bullet b = it.next();
            b.update();
            if (!b.isActive()) {
                it.remove();
            }
        }
    }

    private void shootPattern() {
        double bulletX = bossX;
        double bulletY = bossY + bossHeight / 2;

        switch (shotPattern) {
            case 0: // Single
                createBullet(bulletX, bulletY, -7, 0);
                break;

            case 1: // Spread (3)
                createBullet(bulletX, bulletY, -7, -3);
                createBullet(bulletX, bulletY, -7, 0);
                createBullet(bulletX, bulletY, -7, 3);
                break;

            case 2: // Rapid (5)
                for (int i = 0; i < 5; i++) {
                    createBullet(bulletX, bulletY + (i * 15 - 30), -7, 0);
                }
                break;
        }
    }

    private void createBullet(double x, double y, double vx, double vy) {
        AnimatedBullet bullet = new AnimatedBullet(bulletSpriteImage, x, y, vx, vy);
        bullets.add(bullet);
    }

    public void takeDamage(int damage) {
        if (!alive) return;

        health -= damage;
        if (health < 0) health = 0;

        double healthPercent = (double) health / maxHealth;
        healthBar.setWidth(HEALTH_BAR_WIDTH * healthPercent);

        if (health <= 0) {
            alive = false;
            hitbox.setVisible(false);
            healthBar.setVisible(false);
            healthBarBg.setVisible(false);
            if (sprite != null) sprite.setVisible(false);
            if (weaponSprite != null) weaponSprite.setVisible(false);
        }
    }

    public boolean checkBulletCollision(Bullet bullet) {
        if (!alive || !bullet.isPlayerBullet()) return false;

        double bx = bullet.getCenterX();
        double by = bullet.getCenterY();

        boolean hit = bx >= bossX && bx <= bossX + bossWidth &&
                by >= bossY && by <= bossY + bossHeight;

        if (hit) {
            takeDamage(1);
            bullet.deactivate();
            return true;
        }
        return false;
    }

    // Getters
    public boolean isAlive() { return alive; }
    public List<Bullet> getBullets() { return bullets; }
    public void removeBullet(Bullet bullet) { bullets.remove(bullet); }
    public double getBossX() { return bossX; }
    public double getBossY() { return bossY; }
    public double getBossWidth() { return bossWidth; }
    public double getBossHeight() { return bossHeight; }

    /**
     * AnimatedBullet - Inner class สำหรับกระสุนที่มี animation (4 frames)
     */
    private class AnimatedBullet extends Bullet {
        private AnimatedSprite bulletSprite;
        private int animTick = 0;
        private final int ANIM_SPEED = 3;

        public AnimatedBullet(Image sprite, double x, double y, double vx, double vy) {
            super(sprite, x, y, vx, vy, false);

            if (sprite != null) {
                this.getChildren().clear();
                bulletSprite = new AnimatedSprite(
                        sprite, 4, 4, 0, 0, 32, 32, 32, 32
                );
                bulletSprite.setFitWidth(40);
                bulletSprite.setFitHeight(40);
                bulletSprite.setPreserveRatio(true);
                bulletSprite.setSmooth(false);
                this.getChildren().add(bulletSprite);
            }
        }

        @Override
        public void update() {
            super.update();

            if (bulletSprite != null) {
                animTick++;
                if (animTick >= ANIM_SPEED) {
                    animTick = 0;
                    bulletSprite.tick();
                }
            }
        }
    }
}