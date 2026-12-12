import java.awt.*;
import javax.swing.*;

public class Game {
    private JFrame ball;
    private JFrame leftPaddle;
    private JFrame rightPaddle;
    private paddleKeyListener keyHandler = new paddleKeyListener();

    private int leftScore = 0;
    private int rightScore = 0;
    private JLabel leftScoreLabel;
    private JLabel rightScoreLabel;

    private int leftY = 285;
    private int rightY = 285;
    private int ballX = 620;
    private int ballY = 340;

    private final int NORMAL_SPEED = 12;
    private final int PARRY_BOOST = 3;
    private final int MAX_SPEED = 26;

    private int currentSpeed = NORMAL_SPEED;
    private int parryStreak = 0;
    private int velX = NORMAL_SPEED;
    private int velY = NORMAL_SPEED;

    // Parry windows & cooldowns
    private int leftParryFrames = 0;
    private int leftCooldownFrames = 0;
    private int rightParryFrames = 0;
    private int rightCooldownFrames = 0;

    // Coyote time (grace frames after normal block to still trigger a parry)
    private int leftCoyoteFrames = 0;
    private int rightCoyoteFrames = 0;

    // Hitstop freeze timer
    private int hitstopFrames = 0;

    public Game() {
        leftScoreLabel = createScoreLabel();
        rightScoreLabel = createScoreLabel();

        ball = createFrame(40, 40, 620, 340, null);
        leftPaddle = createFrame(30, 150, 50, leftY, leftScoreLabel);
        rightPaddle = createFrame(30, 150, 1200, rightY, rightScoreLabel);

        ball.addKeyListener(keyHandler);
        leftPaddle.addKeyListener(keyHandler);
        rightPaddle.addKeyListener(keyHandler);

        Timer gameLoop = new Timer(16, e -> updateGame());
        gameLoop.start();
    }

    private JLabel createScoreLabel() {
        JLabel label = new JLabel("0", SwingConstants.CENTER);
        label.setForeground(Color.BLACK);
        label.setFont(new Font("Monospaced", Font.BOLD, 20));
        return label;
    }

    private JFrame createFrame(int width, int height, int x, int y, JLabel label) {
        JFrame f = new JFrame();
        f.setUndecorated(true);
        f.setSize(width, height);
        f.getContentPane().setBackground(Color.WHITE);
        if (label != null) {
            f.add(label);
        }
        f.setLocation(x, y);
        f.setVisible(true);
        return f;
    }

    private void executeParry(boolean isLeft) {
        parryStreak++;
        currentSpeed = Math.min(currentSpeed + PARRY_BOOST, MAX_SPEED);
        velX = isLeft ? currentSpeed : -currentSpeed;
        hitstopFrames = 7; // Freeze ball on paddle for 4 frames (~64ms)
        applyParryColor();

        // Flash the parrying paddle gold during hitstop
        if (isLeft) {
            leftPaddle.getContentPane().setBackground(Color.YELLOW);
        } else {
            rightPaddle.getContentPane().setBackground(Color.YELLOW);
        }
    }

    private void updateParryStates() {
        // Left Parry Input (D)
        if (keyHandler.leftParryTrigger) {
            keyHandler.leftParryTrigger = false;
            if (leftCoyoteFrames > 0) {
                // Late input caught by coyote time! Upgrade block to parry
                leftCoyoteFrames = 0;
                leftCooldownFrames = 40;
                executeParry(true);
            } else if (leftCooldownFrames == 0) {
                leftParryFrames = 5;
                leftCooldownFrames = 40;
            }
        }

        // Right Parry Input (Left Arrow)
        if (keyHandler.rightParryTrigger) {
            keyHandler.rightParryTrigger = false;
            if (rightCoyoteFrames > 0) {
                // Late input caught by coyote time! Upgrade block to parry
                rightCoyoteFrames = 0;
                rightCooldownFrames = 40;
                executeParry(false);
            } else if (rightCooldownFrames == 0) {
                rightParryFrames = 5;
                rightCooldownFrames = 40;
            }
        }

        // Update paddle colors (Yellow during hitstop, Cyan during active parry, White otherwise)
        if (hitstopFrames == 0) {
            if (leftParryFrames > 0) {
                leftParryFrames--;
                leftPaddle.getContentPane().setBackground(Color.CYAN);
            } else {
                leftPaddle.getContentPane().setBackground(Color.WHITE);
            }

            if (rightParryFrames > 0) {
                rightParryFrames--;
                rightPaddle.getContentPane().setBackground(Color.CYAN);
            } else {
                rightPaddle.getContentPane().setBackground(Color.WHITE);
            }
        }

        if (leftCooldownFrames > 0) leftCooldownFrames--;
        if (rightCooldownFrames > 0) rightCooldownFrames--;
        if (leftCoyoteFrames > 0) leftCoyoteFrames--;
        if (rightCoyoteFrames > 0) rightCoyoteFrames--;
    }

        private void applyParryColor() {
            if (currentSpeed <= NORMAL_SPEED + 2) {
                ball.getContentPane().setBackground(Color.WHITE);
            } else if (currentSpeed <= NORMAL_SPEED + 8) {
                ball.getContentPane().setBackground(Color.ORANGE);
            } else {
                ball.getContentPane().setBackground(Color.RED);
            }
        }


    private void resetBall(int direction) {
        ballX = 620;
        ballY = 340;
        parryStreak = 0;
        currentSpeed = NORMAL_SPEED;
        velX = NORMAL_SPEED * direction;
        velY = (velY > 0 ? 1 : -1) * NORMAL_SPEED;
        leftCoyoteFrames = 0;
        rightCoyoteFrames = 0;
        applyParryColor();
    }

    private void updateGame() {
        updateParryStates();

        // Allow players to keep moving paddles during hitstop, but freeze the ball
        if (keyHandler.wPressed && leftY > 0) leftY -= 12;
        if (keyHandler.sPressed && leftY < 570) leftY += 12;
        if (keyHandler.upPressed && rightY > 0) rightY -= 12;
        if (keyHandler.downPressed && rightY < 570) rightY += 12;

        leftPaddle.setLocation(50, leftY);
        rightPaddle.setLocation(1200, rightY);

        if (hitstopFrames > 0) {
            hitstopFrames--;
            return; // Pause ball movement & collisions while hitstop is active
        }

        // Move ball
        ballX += velX;
        ballY += velY;

        // Bounce off top and bottom edges
        if (ballY <= 0) {
            ballY = 0;
            velY = -velY;
        } else if (ballY >= 680) {
            ballY = 680;
            velY = -velY;
        }

        // Bounce off left paddle
        if (velX < 0 && ballX <= 80 && ballX >= 35 && ballY + 40 >= leftY && ballY <= leftY + 150) {
            ballX = 80;
            if (leftParryFrames > 0) {
                leftParryFrames = 0;
                executeParry(true);
            } else {
                parryStreak = 0;
                currentSpeed = NORMAL_SPEED;
                velX = currentSpeed;
                leftCoyoteFrames = 4; // Open 4-frame grace window for late parry
                applyParryColor();
            }
        }

        // Bounce off right paddle
        if (velX > 0 && ballX + 40 >= 1200 && ballX + 40 <= 1245 && ballY + 40 >= rightY && ballY <= rightY + 150) {
            ballX = 1160;
            if (rightParryFrames > 0) {
                rightParryFrames = 0;
                executeParry(false);
            } else {
                
                parryStreak = 0;
                currentSpeed = Math.max(NORMAL_SPEED, currentSpeed - 1); 
                velX = currentSpeed;
                leftCoyoteFrames = 4;
                applyParryColor();

            }
        }

        // Right player scores
        if (ballX < 0) {
            rightScore++;
            rightScoreLabel.setText(String.valueOf(rightScore));
            resetBall(1);
        }

        // Left player scores
        if (ballX > 1280) {
            leftScore++;
            leftScoreLabel.setText(String.valueOf(leftScore));
            resetBall(-1);
        }

        ball.setLocation(ballX, ballY);
    }

    public static void main(String[] args) {
        new Game();
    }
}
