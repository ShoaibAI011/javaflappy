package com.example.javaflappy;
import javafx.animation.AnimationTimer;
import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.application.Application;
import javafx.scene.Group;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import javafx.util.Duration;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import java.io.File;
import javafx.scene.layout.StackPane;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Random;

/**
 * Created by tonysaavedra on 6/21/16.
 */
public class FlappyBird extends Application {
    private int APP_HEIGHT = 700;
    private int APP_WIDTH = 400;
    private int TOTAL_SCORE = 0;
    private double motionTime, elapsedTime;
    private boolean GAME_START, HIT_PIPE, GAME_OVER;
    private LongValue startNanoTime;
    private Sprite firstFloor, secondFloor, birdSprite;
    private Bird bird;
    private Text scoreLabel;
    private GraphicsContext gc, birdGC;
    private AnimationTimer timer;
    private ArrayList<Pipe> pipes;
    private Sound coin, hit, wing, swoosh, die, heli;
    private ImageView gameOver, startGame;
    private Group root;

    // Physics constants
    private static final double GRAVITY = 800;
    private static final double JUMP_VELOCITY = -350;

    @Override
    public void start(Stage primaryStage) throws Exception {
        primaryStage.setTitle("Flappy Bird");
        primaryStage.setResizable(false);

        Parent root = getContent();
        Scene main = new Scene(root, APP_WIDTH, APP_HEIGHT);
        setKeyFunctions(main);
        primaryStage.setScene(main);
        primaryStage.show();

        startGame();
    }

    private void setKeyFunctions(Scene scene) {
        scene.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.SPACE) {
                setOnUserInput();
            }
        });

        scene.setOnMousePressed(e -> {
            setOnUserInput();
        });
    }

    private void setOnUserInput() {
        if (!HIT_PIPE) {
            if (!GAME_START) {
                root.getChildren().remove(startGame);
                swoosh.playClip();
                GAME_START = true;
                birdSprite.setVelocity(0, JUMP_VELOCITY);
            } else {
                wing.playClip();
                birdSprite.setVelocity(0, JUMP_VELOCITY);
            }
        }
        if (GAME_OVER) {
            startNewGame();
        }
    }

    private Parent getContent() {
        root = new Group();
        Canvas canvas = new Canvas(APP_WIDTH, APP_HEIGHT);
        Canvas birdCanvas = new Canvas(APP_WIDTH, APP_HEIGHT);
        gc = canvas.getGraphicsContext2D();
        birdGC = birdCanvas.getGraphicsContext2D();

        ImageView bg = setBackground();
        setFloor();
        pipes = new ArrayList<>();
        setPipes();
        setBird();
        setLabels();
        setSounds();

        root.getChildren().addAll(bg, canvas, birdCanvas, scoreLabel, startGame);
        return root;
    }

    private ImageView setBackground() {
        Random random = new Random();
        int bg = random.nextInt(2);
        String filePath = bg > 0 ? "images/background.png" : "images/background_night.png";
        ImageView imageView = new ImageView(new Image(getClass().getResource(filePath).toExternalForm()));
        imageView.setFitWidth(APP_WIDTH);
        imageView.setFitHeight(APP_HEIGHT);
        return imageView;
    }

    private void setLabels() {
        scoreLabel = new Text("0");
        scoreLabel.setFont(Font.font("Courier", FontWeight.EXTRA_BOLD, 50));
        scoreLabel.setStroke(Color.BLACK);
        scoreLabel.setFill(Color.WHITE);
        scoreLabel.setLayoutX(20);
        scoreLabel.setLayoutY(40);

        gameOver = new ImageView(new Image(getClass().getResource("images/game_over.png").toExternalForm()));
        gameOver.setFitWidth(178);
        gameOver.setFitHeight(50);
        gameOver.setLayoutX(110);
        gameOver.setLayoutY(100);

        startGame = new ImageView(new Image(getClass().getResource("images/ready.png").toExternalForm()));
        startGame.setFitWidth(178);
        startGame.setFitHeight(50);
        startGame.setLayoutX(100);
        startGame.setLayoutY(100);
    }

    private void setSounds() {
        coin = new Sound("sounds/score.mp3");
        hit = new Sound("sounds/hit.mp3");
        wing = new Sound("sounds/wing.mp3");
        swoosh = new Sound("sounds/swoosh.mp3");
        die = new Sound("sounds/die.mp3");
        heli = new Sound("sounds/heli.mp3");
    }

    private void setBird() {
        bird = new Bird();
        birdSprite = bird.getBird();
        birdSprite.render(gc);
    }

    private void setFloor() {
        firstFloor = new Sprite();
        firstFloor.resizeImage("images/floor.png", 400, 140);
        firstFloor.setPositionXY(0, APP_HEIGHT - 100);
        firstFloor.setVelocity(-.4, 0);
        firstFloor.render(birdGC);

        secondFloor = new Sprite();
        secondFloor.resizeImage("images/floor.png", 400, 140);
        secondFloor.setPositionXY(firstFloor.getWidth(), APP_HEIGHT - 100);
        secondFloor.setVelocity(-.4, 0);
        secondFloor.render(gc);
    }

    private void startGame() {
        startNanoTime = new LongValue(System.nanoTime());
        
        // Play helicopter sound at game start
        heli.playClip();

        timer = new AnimationTimer() {
            public void handle(long now) {
                elapsedTime = (now - startNanoTime.value) / 1000000000.0;
                startNanoTime.value = now;

                gc.clearRect(0, 0, APP_WIDTH, APP_HEIGHT);
                birdGC.clearRect(0, 0, APP_WIDTH, APP_HEIGHT);
                moveFloor();

                if (GAME_START) {
                    // Apply gravity
                    if (!HIT_PIPE) {
                        birdSprite.addVelocity(0, GRAVITY * elapsedTime);
                        birdSprite.update(elapsedTime);
                        birdSprite.render(birdGC);
                    }

                    renderPipes();
                    checkPipeScroll();
                    updateTotalScore();

                    if (birdHitPipe()) {
                        playHitSound();       // Optional: Play the hit sound immediately
                        triggerCrashVideo();  // This handles stopping the game and playing the video
                        return;               // Stop the rest of the loop immediately
                    }

                    if (birdHitFloor()) {
                        if (!root.getChildren().contains(gameOver)) {
                            root.getChildren().add(gameOver);
                            playHitSound();
                            showHitEffect();
                        }
                        timer.stop();
                        GAME_OVER = true;
                        die.playClip();
                    }
                }
            }
        };
        timer.start();
    }

    private void startNewGame() {
        root.getChildren().remove(gameOver);
        root.getChildren().add(startGame);
        pipes.clear();
        setFloor();
        setPipes();
        setBird();
        resetVariables();
        timer.start();
        root.requestFocus();

    }

    private void resetVariables() {
        updateScoreLabel(0);
        TOTAL_SCORE = 0;
        HIT_PIPE = false;
        GAME_OVER = false;
        GAME_START = false;
    }



    private void updateTotalScore() {
        if (!HIT_PIPE) {
            for (Pipe pipe : pipes) {
                if (pipe.getPipe().getPositionX() == birdSprite.getPositionX()) {
                    updateScoreLabel(++TOTAL_SCORE);
                    coin.playClip();
                    break;
                }
            }
        }
    }

    private void updateScoreLabel(int score) {
        scoreLabel.setText(Integer.toString(score));
    }

    private void moveFloor() {
        firstFloor.render(gc);
        secondFloor.render(gc);
        firstFloor.update(5);
        secondFloor.update(5);
        if (firstFloor.getPositionX() <= -APP_WIDTH) {
            firstFloor.setPositionXY(secondFloor.getPositionX() + secondFloor.getWidth(),
                    APP_HEIGHT - 100);
        } else if (secondFloor.getPositionX() <= -APP_WIDTH) {
            secondFloor.setPositionXY(firstFloor.getPositionX() + firstFloor.getWidth(),
                    APP_HEIGHT - 100);
        }
    }

    private void animateBird() {
        birdSprite.render(birdGC);
        birdSprite.update(elapsedTime);
    }

    private boolean birdHitPipe() {
        for (Pipe pipe : pipes) {
            if (!HIT_PIPE && birdSprite.intersectsSprite(pipe.getPipe())) {
                HIT_PIPE = true;
                showHitEffect();
                return true;
            }
        }
        return false;
    }

    private void showHitEffect() {
        ParallelTransition parallelTransition = new ParallelTransition();
        FadeTransition fadeTransition = new FadeTransition(Duration.seconds(0.10), root);
        fadeTransition.setToValue(0);
        fadeTransition.setCycleCount(2);
        fadeTransition.setAutoReverse(true);
        parallelTransition.getChildren().add(fadeTransition);
        parallelTransition.play();
    }

    private void playHitSound() {
        hit.playClip();
    }

    private boolean birdHitFloor() {
        return birdSprite.intersectsSprite(firstFloor) ||
                birdSprite.intersectsSprite(secondFloor) ||
                birdSprite.getPositionX() < 0;
    }

    private void stopScroll() {
        for (Pipe pipe : pipes) {
            pipe.getPipe().setVelocity(0, 0);
        }
        firstFloor.setVelocity(0, 0);
        secondFloor.setVelocity(0, 0);
    }

    private void checkPipeScroll() {
        if (pipes.size() > 0) {
            Sprite p = pipes.get(pipes.size() - 1).getPipe();
            if (p.getPositionX() == APP_WIDTH / 2 - 80) {
                setPipes();
            } else if (p.getPositionX() <= -p.getWidth()) {
                pipes.remove(0);
                pipes.remove(0);
            }
        }
    }

    private void setPipes() {
        // Dynamic gap calculation
        int startGap = 200; // Initial wide gap
        int minGap = 100;   // Minimum gap
        int gapDecay = 5;   // How much the gap decreases per score
        
        int currentGap = Math.max(minGap, startGap - (TOTAL_SCORE * gapDecay));
        
        int height = getRandomPipeHeight(currentGap); // This will be the top pipe height

        Pipe pipe = new Pipe(true, APP_HEIGHT - 100 - height - currentGap); // Bottom pipe height
        Pipe downPipe = new Pipe(false, height); // Top pipe height

        pipe.getPipe().setVelocity(-.4, 0);
        downPipe.getPipe().setVelocity(-.4, 0);

        pipe.getPipe().render(gc);
        downPipe.getPipe().render(gc);

        pipes.addAll(Arrays.asList(pipe, downPipe));
    }

    private int getRandomPipeHeight(int gap) {
        int maxPipeHeight = APP_HEIGHT - 100 - gap - 50; // 50 is min height for bottom pipe
        int minPipeHeight = 50;
        return (int) (Math.random() * (maxPipeHeight - minPipeHeight)) + minPipeHeight;
    }

    private void renderPipes() {
        for (Pipe pipe : pipes) {
            Sprite p = pipe.getPipe();
            p.render(gc);
            p.update(5);
        }
    }

    public class LongValue {
        public long value;

        public LongValue(long i) {
            this.value = i;
        }
    }
    public void triggerCrashVideo() {
        // 1. Stop the game loop immediately
        if (timer != null) {
            timer.stop();
        }

        try {
            Stage stage = (Stage) root.getScene().getWindow();
            Scene scene = root.getScene();
            Parent gameRoot = scene.getRoot(); // Save the actual game view

            // 2. Create a temporary container JUST for the video
            StackPane videoRoot = new StackPane();
            videoRoot.setStyle("-fx-background-color: black;"); // Ensures no white borders

            String videoPath = getClass().getResource("crash_video.mp4").toExternalForm();
            Media media = new Media(videoPath);
            MediaPlayer mediaPlayer = new MediaPlayer(media);
            MediaView mediaView = new MediaView(mediaPlayer);

            // 3. Force video to fill the screen strictly
            mediaView.setPreserveRatio(false);
            mediaView.fitWidthProperty().bind(stage.widthProperty());
            mediaView.fitHeightProperty().bind(stage.heightProperty());

            videoRoot.getChildren().add(mediaView);

            // 4. SWAP THE ROOT: Remove game, show video
            scene.setRoot(videoRoot);
            stage.setFullScreen(true);

            mediaPlayer.play();

            // 5. When video ends, swap back to game
            mediaPlayer.setOnEndOfMedia(() -> {
                stage.setFullScreen(false);
                scene.setRoot(gameRoot); // Put the game back

                // NOW show Game Over stuff
                if (!root.getChildren().contains(gameOver)) {
                    root.getChildren().add(gameOver);
                }
                playHitSound();
                GAME_OVER = true;
            });

        } catch (Exception e) {
            System.out.println("Video Error: " + e.getMessage());
            // Fallback
            if (!root.getChildren().contains(gameOver)) {
                root.getChildren().add(gameOver);
            }
            GAME_OVER = true;
        }
    }
}
