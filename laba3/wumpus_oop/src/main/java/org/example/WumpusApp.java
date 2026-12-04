package org.example;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.geometry.*;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import javafx.stage.Stage;

import java.util.List;

public class WumpusApp extends Application {

    private static final int TILE = 48;

    private World world;
    private Hunter hunter;
    private QLearning q;
    private Trainer trainer;

    private Canvas canvas;
    private StackPane board;
    private GridPane grid;

    private Spinner<Integer> sizeSpinner;
    private Spinner<Integer> episodesSpinner;

    private Label hunterInfo;
    private Label worldInfo;
    private Label sensorInfo;
    private Label message;

    private boolean trained = false;

    private AnimationTimer timer;

    @Override
    public void start(Stage stage) {

        sizeSpinner = new Spinner<>(4, 12, 6, 1);
        sizeSpinner.setEditable(true);
        sizeSpinner.setPrefWidth(70);

        episodesSpinner = new Spinner<>(1, 1000000, 1000, 100);
        episodesSpinner.setEditable(true);
        episodesSpinner.setPrefWidth(100);

        Button fresh = new Button("Новая пещера");
        Button train = new Button("Обучить");
        Button run = new Button("Запустить");
        Button step = new Button("Шаг");

        HBox top = new HBox(
                8,
                new Label("Размер N×N:"),
                sizeSpinner,
                fresh,
                new Label("Эпохи:"),
                episodesSpinner,
                train,
                run,
                step
        );

        top.setAlignment(Pos.CENTER);
        top.setPadding(new Insets(8));

        hunterInfo = new Label();
        worldInfo = new Label();
        sensorInfo = new Label();
        message = new Label("Создайте пещеру.");

        for (Label label : new Label[]{
                hunterInfo, worldInfo, sensorInfo, message
        }) {
            label.setWrapText(true);
            label.setMaxWidth(240);
        }

        VBox hunterBox = new VBox(
                5,
                new Label("Состояние охотника"),
                hunterInfo
        );

        VBox worldBox = new VBox(
                5,
                new Label("Объекты"),
                worldInfo
        );

        VBox sensorsBox = new VBox(
                5,
                new Label("Датчики"),
                sensorInfo
        );

        VBox info = new VBox(
                14,
                hunterBox,
                new Separator(),
                worldBox,
                new Separator(),
                sensorsBox,
                new Separator(),
                message
        );

        info.setPadding(new Insets(12));
        info.setPrefWidth(260);

        BorderPane root = new BorderPane();
        root.setTop(top);
        root.setRight(info);

        fresh.setOnAction(e -> {
            commitSize();
            commitEpisodes();
            newWorld();
            root.setCenter(board);
        });

        train.setOnAction(e -> {
            stopTimer();
            commitEpisodes();

            try {
                trainer.train(episodesSpinner.getValue());
                trained = true;

                message.setText(
                        "Обучение завершено. Можно запускать охотника."
                );

            } catch (Exception ex) {
                trained = false;
                message.setText(
                        "Ошибка обучения: " + ex.getMessage()
                );
            }
        });

        run.setOnAction(e -> run());
        step.setOnAction(e -> oneStep());

        newWorld();

        root.setCenter(board);

        stage.setTitle("World of Wumpus");
        stage.setScene(new Scene(root));
        stage.show();
    }

    private void commitSize() {
        try {
            int value = Integer.parseInt(
                    sizeSpinner.getEditor().getText().trim()
            );

            if (value < 4 || value > 12) {
                throw new NumberFormatException();
            }

            sizeSpinner.getValueFactory().setValue(value);

        } catch (Exception e) {
            sizeSpinner.getValueFactory().setValue(6);
        }
    }

    private void commitEpisodes() {
        try {
            int value = Integer.parseInt(
                    episodesSpinner.getEditor().getText().trim()
            );

            if (value < 1) {
                throw new NumberFormatException();
            }

            episodesSpinner.getValueFactory().setValue(value);

        } catch (Exception e) {
            episodesSpinner.getValueFactory().setValue(1000);
        }
    }

    private void newWorld() {
        stopTimer();

        world = new World(sizeSpinner.getValue());
        hunter = new Hunter(world);

        q = new QLearning();
        trainer = new Trainer(world, q);

        trained = false;

        grid = new GridPane();
        grid.setAlignment(Pos.CENTER);

        for (int y = 0; y < world.getSize(); y++) {
            for (int x = 0; x < world.getSize(); x++) {
                StackPane pane = new StackPane();
                pane.setPrefSize(TILE, TILE);
                grid.add(pane, x, y);
            }
        }

        canvas = new Canvas(
                world.getSize() * TILE,
                world.getSize() * TILE
        );

        board = new StackPane(grid, canvas);

        draw();

        message.setText(
                "Пещера создана. Охотник смотрит на восток."
        );
    }

    private StackPane cellPane(int x, int y) {
        for (javafx.scene.Node node : grid.getChildren()) {

            int cx = GridPane.getColumnIndex(node) == null
                    ? 0 : GridPane.getColumnIndex(node);

            int cy = GridPane.getRowIndex(node) == null
                    ? 0 : GridPane.getRowIndex(node);

            if (cx == x && cy == y) {
                return (StackPane) node;
            }
        }

        return null;
    }

    private void draw() {

        for (int y = 0; y < world.getSize(); y++) {
            for (int x = 0; x < world.getSize(); x++) {

                Cell cell = world.getCell(x, y);

                String text = "";
                Color color = Color.WHITE;

                switch (cell.getType()) {

                    case PIT:
                        color = Color.DARKSLATEGRAY;
                        text = "ЯМА";
                        break;

                    case WUMPUS:
                        color = Color.INDIANRED;
                        text = "W";
                        break;

                    case GOLD:
                        color = Color.GOLD;
                        text = "G";
                        break;

                    case START:
                        color = Color.LIGHTGREEN;
                        text = "СТАРТ";
                        break;

                    default:
                        break;
                }

                if (x == hunter.getX() && y == hunter.getY()) {
                    color = Color.LIGHTBLUE;
                }

                StackPane pane = cellPane(x, y);

                pane.setStyle(
                        "-fx-background-color:" + hex(color)
                                + ";-fx-border-color:#777;"
                );

                pane.getChildren().clear();

                if (!text.isEmpty()) {
                    pane.getChildren().add(new Label(text));
                }
            }
        }

        GraphicsContext gc = canvas.getGraphicsContext2D();

        gc.clearRect(
                0,
                0,
                canvas.getWidth(),
                canvas.getHeight()
        );

        gc.setStroke(Color.DARKORANGE);
        gc.setLineWidth(4);

        List<int[]> path = hunter.getPath();

        for (int i = 1; i < path.size(); i++) {

            int[] a = path.get(i - 1);
            int[] b = path.get(i);

            gc.strokeLine(
                    a[0] * TILE + TILE / 2.0,
                    a[1] * TILE + TILE / 2.0,
                    b[0] * TILE + TILE / 2.0,
                    b[1] * TILE + TILE / 2.0
            );
        }

        double cx = hunter.getX() * TILE + TILE / 2.0;
        double cy = hunter.getY() * TILE + TILE / 2.0;

        gc.setFill(Color.DARKBLUE);
        gc.setFont(Font.font("Arial", FontWeight.BOLD, 20));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setTextBaseline(VPos.CENTER);

        gc.fillText("H", cx, cy);

        String arrow = "→";
        double ax = cx + 17;
        double ay = cy;

        switch (hunter.getDirection()) {

            case NORTH:
                arrow = "↑";
                ax = cx + 15;
                ay = cy - 14;
                break;

            case EAST:
                arrow = "→";
                ax = cx + 17;
                break;

            case SOUTH:
                arrow = "↓";
                ax = cx + 15;
                ay = cy + 14;
                break;

            case WEST:
                arrow = "←";
                ax = cx - 17;
                break;
        }

        gc.setFont(Font.font("Arial", FontWeight.BOLD, 17));
        gc.fillText(arrow, ax, ay);

        hunterInfo.setText(
                "Положение: (" + (hunter.getX() + 1)
                        + ", " + (hunter.getY() + 1) + ")"
                        + "\nНаправление: "
                        + hunter.getDirection().getTitle()
                        + "\nСостояние: "
                        + (hunter.isAlive() ? "жив" : "погиб")
                        + "\nСтрела: "
                        + (hunter.hasArrow() ? "есть" : "использована")
                        + "\nЗолото: "
                        + (hunter.hasGold() ? "взято" : "не взято")
        );

        worldInfo.setText(
                "Вампус: "
                        + (hunter.hasKilledWumpus() ? "убит" : "жив")
                        + "\nЗолото на карте: "
                        + (world.hasGold(
                                world.getGoldX(),
                                world.getGoldY()
                        ) ? "есть" : "нет")
        );

        Cell current = world.getCell(
                hunter.getX(),
                hunter.getY()
        );

        sensorInfo.setText(
                "Запах: " + (current.hasSmell() ? "есть" : "нет")
                        + "\nВетер: "
                        + (current.hasBreeze() ? "есть" : "нет")
                        + "\nБлеск: "
                        + (current.hasGlitter() ? "есть" : "нет")
                        + "\nУдар: "
                        + (current.hasBump() ? "есть" : "нет")
                        + "\nКрик: "
                        + (current.hasScream() ? "есть" : "нет")
        );
    }

    private String hex(Color color) {
        return String.format(
                "#%02X%02X%02X",
                (int) (color.getRed() * 255),
                (int) (color.getGreen() * 255),
                (int) (color.getBlue() * 255)
        );
    }

    private void oneStep() {

        if (!trained) {
            message.setText("Сначала нажмите «Обучить».");
            return;
        }

        if (hunter.isFinished()) {
            finish();
            return;
        }

        // Выбираем действие непосредственно из обученной Q-таблицы.
        Action action = q.choose(
                hunter.getX(),
                hunter.getY(),
                hunter.getDirection(),
                hunter.hasKilledWumpus(),
                hunter.hasArrow(),
                false
        );

        hunter.execute(action);

        draw();

        if (hunter.hasWon() || !hunter.isAlive()) {
            finish();
        } else {
            message.setText("Действие: " + action);
        }
    }

    private void run() {

        if (!trained) {
            message.setText("Сначала нажмите «Обучить».");
            return;
        }

        if (hunter.isFinished()) {
            finish();
            return;
        }

        stopTimer();

        timer = new AnimationTimer() {

            private long last;

            @Override
            public void handle(long now) {

                if (now - last < 300_000_000L) {
                    return;
                }

                last = now;

                oneStep();

                if (hunter.isFinished()) {
                    stop();
                }
            }
        };

        timer.start();
    }

    private void finish() {
        stopTimer();

        if (hunter.hasWon()) {
            message.setText(
                    "ПОБЕДА: Вампус убит, золото забрано!"
            );

        } else if (!hunter.isAlive()) {
            message.setText(
                    "ПОРАЖЕНИЕ: охотник погиб."
            );
        }
    }

    private void stopTimer() {
        if (timer != null) {
            timer.stop();
            timer = null;
        }
    }

    @Override
    public void stop() {
        stopTimer();
    }
}