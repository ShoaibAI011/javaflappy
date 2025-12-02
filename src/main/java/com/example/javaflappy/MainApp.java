package com.example.javaflappy;

import javafx.application.Application;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.stage.Stage;

/**
 * Created by tonysaavedra on 6/23/16.
 */
public class MainApp extends Application {
    public static boolean GAME_SET;

    private Parent createContent() {
        Pane root = new Pane();

        ImageView title = new ImageView(new Image(getClass().getResource("images/stage.jpg").toExternalForm()));
        title.setFitWidth(800);
        title.setFitHeight(400);
        title.setLayoutX(0);
        title.setLayoutY(0);



//        Rectangle bg = new Rectangle(600, 300);
//        bg.setFill(Color.rgb(255,5,5 ));

//        Text inst = new Text("Use the pace Bar or\nMouse Click to Start");
//        inst.setFont(Font.font("Courier", FontWeight.EXTRA_BOLD, 25));
//        inst.setFill(Color.WHITE);
//        inst.setStroke(Color.BLACK);
//        inst.setLayoutX(140);
//        inst.setLayoutY(230);

        root.getChildren().addAll(title);
        return root;
    }

    public void startGame() {
        if (!GAME_SET) {
            GAME_SET = true;
            FlappyBird game = new FlappyBird();
            Stage st = new Stage();
            try {
                game.start(st);
            } catch (Exception e1) {
                e1.printStackTrace();
            }
        }
    }

    @Override
    public void start(Stage primaryStage) throws Exception {
        Scene scene = new Scene(createContent());
        scene.setOnKeyPressed(e -> {
            startGame();
        });
        scene.setOnMousePressed(e -> {
            startGame();
        });
        primaryStage.setTitle("Flappy Bird");
        primaryStage.setScene(scene);
        primaryStage.setResizable(false);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}