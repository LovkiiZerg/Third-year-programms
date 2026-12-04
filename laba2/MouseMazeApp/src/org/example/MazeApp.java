package org.example;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Point2D;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.StrokeLineCap;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.List;

public class MazeApp extends Application {
    private static final int DEFAULT_WIDTH = 15;
    private static final int DEFAULT_HEIGHT = 15;

    private static final int TILE_SIZE = 28;
    private static final int GAP = 1;
    private static final int GRID_PADDING = 8;
    private static final int TRAINING_EPISODES = 3000;

    private Maze maze;
    private Mouse mouse;
    private QLearning qLearning;

    private Label[][] tiles;
    private Label statusLabel;

    private Button trainButton;
    private Button runButton;
    private Button newMazeButton;

    private Spinner<Integer> widthSpinner;
    private Spinner<Integer> heightSpinner;

    private Canvas trailCanvas;
    private final List<Point2D> trail = new ArrayList<>();

    private Timeline animation;
    private boolean trained = false;

    @Override
    public void start(Stage stage) {
        maze = new Maze(DEFAULT_WIDTH, DEFAULT_HEIGHT);
        mouse = new Mouse(maze.getStartX(), maze.getStartY());
        qLearning = new QLearning(
                maze.getWidth(), maze.getHeight());

        widthSpinner = new Spinner<>(7, 31, DEFAULT_WIDTH, 1);
        heightSpinner = new Spinner<>(7, 31, DEFAULT_HEIGHT, 1);

        widthSpinner.setEditable(false);
        heightSpinner.setEditable(false);
        widthSpinner.setPrefWidth(85);
        heightSpinner.setPrefWidth(85);

        HBox sizeControls = new HBox(
                8,
                new Label("Ширина:"),
                widthSpinner,
                new Label("Высота:"),
                heightSpinner
        );
        sizeControls.setAlignment(Pos.CENTER);

        trainButton = new Button("Обучить мышь");
        runButton = new Button("Запустить мышь");
        newMazeButton = new Button("Новый лабиринт");

        trainButton.setOnAction(event -> trainMouse());
        runButton.setOnAction(event -> runMouse());
        newMazeButton.setOnAction(event -> createNewMaze());

        String buttonStyle =
                "-fx-font-size: 13px;"
                + "-fx-padding: 8px 11px;"
                + "-fx-cursor: hand;";

        trainButton.setStyle(buttonStyle);
        runButton.setStyle(buttonStyle);
        newMazeButton.setStyle(buttonStyle);

        HBox buttons = new HBox(
                8, trainButton, runButton, newMazeButton);
        buttons.setAlignment(Pos.CENTER);

        statusLabel = new Label(
                "Выбери размер и нажми «Новый лабиринт» "
                        + "или начни обучение.");
        statusLabel.setWrapText(true);
        statusLabel.setAlignment(Pos.CENTER);
        statusLabel.setStyle(
                "-fx-font-size: 13px; -fx-text-fill: #263238;");

        VBox bottom = new VBox(
                8, sizeControls, buttons, statusLabel);
        bottom.setAlignment(Pos.CENTER);
        bottom.setPadding(new Insets(10));

        Label title = new Label("Мышь ищет сыр");
        title.setStyle(
                "-fx-font-size: 22px; -fx-font-weight: bold;");

        Label legend = new Label(
                "🚪 Вход   🧀 Сыр/выход   💧 Вода   ⚠ Ловушка   "
                        + "🟠 След мыши");

        VBox top = new VBox(5, title, legend);
        top.setAlignment(Pos.CENTER);
        top.setPadding(new Insets(12));

        StackPane mazeView = createMazeView();

        BorderPane root = new BorderPane();
        root.setTop(top);
        root.setCenter(mazeView);
        root.setBottom(bottom);
        root.setStyle("-fx-background-color: #f4f6f8;");

        Scene scene = new Scene(root);

        stage.setTitle("Mouse Maze — Q-learning");
        stage.setScene(scene);
        stage.setMinWidth(560);
        stage.setMinHeight(550);
        stage.show();

        renderMaze();
    }

    private StackPane createMazeView() {
        GridPane grid = new GridPane();
        grid.setAlignment(Pos.CENTER);
        grid.setHgap(GAP);
        grid.setVgap(GAP);
        grid.setPadding(new Insets(GRID_PADDING));
        grid.setStyle("-fx-background-color: #cbd5dc;");

        int width = maze.getWidth();
        int height = maze.getHeight();

        tiles = new Label[height][width];

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Label tile = new Label();
                tile.setMinSize(TILE_SIZE, TILE_SIZE);
                tile.setPrefSize(TILE_SIZE, TILE_SIZE);
                tile.setMaxSize(TILE_SIZE, TILE_SIZE);
                tile.setAlignment(Pos.CENTER);
                tile.setStyle("-fx-font-size: 16px;");

                tiles[y][x] = tile;
                grid.add(tile, x, y);
            }
        }

        double canvasWidth = 2 * GRID_PADDING
                + width * TILE_SIZE
                + (width - 1) * GAP;

        double canvasHeight = 2 * GRID_PADDING
                + height * TILE_SIZE
                + (height - 1) * GAP;

        trailCanvas = new Canvas(canvasWidth, canvasHeight);
        trailCanvas.setMouseTransparent(true);

        // Canvas находится поверх сетки и рисует след мыши.
        return new StackPane(grid, trailCanvas);
    }

    private void renderMaze() {
        for (int y = 0; y < maze.getHeight(); y++) {
            for (int x = 0; x < maze.getWidth(); x++) {
                Label tile = tiles[y][x];
                Cell cell = maze.getCell(x, y);

                String text;
                String color;

                switch (cell) {
                    case WALL:
                        text = "";
                        color = "#263238";
                        break;
                    case PATH:
                        text = "";
                        color = "#ffffff";
                        break;
                    case START:
                        text = "🚪";
                        color = "#b8e6b8";
                        break;
                    case CHEESE:
                        text = "🧀";
                        color = "#ffe082";
                        break;
                    case WATER:
                        text = "💧";
                        color = "#b3e5fc";
                        break;
                    case TRAP:
                        text = "⚠";
                        color = "#ffcdd2";
                        break;
                    default:
                        text = "";
                        color = "#ffffff";
                }

                tile.setText(text);
                tile.setStyle(
                        "-fx-background-color: " + color + ";"
                        + "-fx-font-size: 16px;"
                        + "-fx-alignment: center;");
            }
        }

        drawTrail();
    }

    private Point2D cellCenter(int x, int y) {
        double centerX = GRID_PADDING
                + x * (TILE_SIZE + GAP)
                + TILE_SIZE / 2.0;

        double centerY = GRID_PADDING
                + y * (TILE_SIZE + GAP)
                + TILE_SIZE / 2.0;

        return new Point2D(centerX, centerY);
    }

    private void drawTrail() {
        GraphicsContext gc = trailCanvas.getGraphicsContext2D();
        gc.clearRect(
                0, 0, trailCanvas.getWidth(), trailCanvas.getHeight());

        // Рисуем непрерывную оранжевую полоску по маршруту.
        if (trail.size() > 1) {
            gc.setStroke(Color.web("#ff5722", 0.9));
            gc.setLineWidth(7);
            gc.setLineCap(StrokeLineCap.ROUND);
            gc.setLineJoin(javafx.scene.shape.StrokeLineJoin.ROUND);

            for (int i = 1; i < trail.size(); i++) {
                Point2D from = trail.get(i - 1);
                Point2D to = trail.get(i);

                gc.strokeLine(
                        from.getX(), from.getY(),
                        to.getX(), to.getY());
            }
        }

        // Рисуем мышь поверх полоски.
        Point2D current = cellCenter(mouse.getX(), mouse.getY());
        gc.setFont(javafx.scene.text.Font.font(19));
        gc.setTextAlign(javafx.scene.text.TextAlignment.CENTER);
        gc.setTextBaseline(javafx.geometry.VPos.CENTER);
        gc.fillText("🐭", current.getX(), current.getY());
    }

    private void trainMouse() {
        stopAnimation();

        trainButton.setDisable(true);
        runButton.setDisable(true);
        newMazeButton.setDisable(true);
        widthSpinner.setDisable(true);
        heightSpinner.setDisable(true);

        statusLabel.setText("Мышь обучается...");

        Maze trainingMaze = maze;
        QLearning trainingAgent = qLearning;

        Thread thread = new Thread(() -> {
            try {
                new Training(
                        trainingMaze,
                        trainingAgent,
                        TRAINING_EPISODES
                ).run();

                Platform.runLater(() -> {
                    trained = true;
                    setControlsDisabled(false);
                    statusLabel.setText(
                            "Обучение завершено! Запусти мышь.");
                });
            } catch (Exception exception) {
                Platform.runLater(() -> {
                    setControlsDisabled(false);
                    statusLabel.setText(
                            "Ошибка обучения: "
                                    + exception.getMessage());
                });
            }
        });

        thread.setDaemon(true);
        thread.start();
    }

    private void runMouse() {
        stopAnimation();

        mouse.setPosition(maze.getStartX(), maze.getStartY());

        trail.clear();
        trail.add(cellCenter(mouse.getX(), mouse.getY()));
        drawTrail();

        Trainer trainer = new Trainer(maze, qLearning);
        List<Action> path = trainer.findPath();

        if (path.isEmpty()) {
            statusLabel.setText(
                    maze.isCheese(mouse.getX(), mouse.getY())
                            ? "Мышь уже нашла сыр!"
                            : "Не удалось построить маршрут.");
            return;
        }

        setControlsDisabled(true);

        statusLabel.setText(
                (trained ? "Обученная мышь" : "Мышь ищет путь")
                        + " движется к сыру...");

        animation = new Timeline();

        for (int i = 0; i < path.size(); i++) {
            Action action = path.get(i);
            int step = i + 1;

            animation.getKeyFrames().add(
                    new KeyFrame(
                            Duration.millis(step * 160),
                            event -> {
                                mouse.move(action);

                                // Запоминаем каждую клетку пути.
                                trail.add(cellCenter(
                                        mouse.getX(), mouse.getY()));

                                drawTrail();
                            }
                    )
            );
        }

        animation.setOnFinished(event -> {
            setControlsDisabled(false);

            statusLabel.setText(
                    maze.isCheese(mouse.getX(), mouse.getY())
                            ? "Ура! Мышь нашла сыр и вышла!"
                            : "Маршрут завершён.");
        });

        animation.play();
    }

    private void createNewMaze() {
        stopAnimation();

        int selectedWidth = widthSpinner.getValue();
        int selectedHeight = heightSpinner.getValue();

        maze = new Maze(selectedWidth, selectedHeight);
        mouse = new Mouse(maze.getStartX(), maze.getStartY());
        qLearning = new QLearning(
                maze.getWidth(), maze.getHeight());

        trained = false;
        trail.clear();

        // Перестраиваем сетку под новые размеры.
        StackPane mazeView = createMazeView();

        BorderPane root = (BorderPane) trainButton
                .getScene().getRoot();

        root.setCenter(mazeView);

        setControlsDisabled(false);
        renderMaze();

        statusLabel.setText(
                "Создан лабиринт "
                        + maze.getWidth() + " × " + maze.getHeight()
                        + ". Обучи мышь или запусти её.");
    }

    private void stopAnimation() {
        if (animation != null) {
            animation.stop();
            animation = null;
        }
    }

    private void setControlsDisabled(boolean disabled) {
        trainButton.setDisable(disabled);
        runButton.setDisable(disabled);
        newMazeButton.setDisable(disabled);
        widthSpinner.setDisable(disabled);
        heightSpinner.setDisable(disabled);
    }

    @Override
    public void stop() {
        stopAnimation();
    }
}