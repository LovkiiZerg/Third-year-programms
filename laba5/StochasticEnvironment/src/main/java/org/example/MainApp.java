package org.example;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import javafx.util.Duration;

public class MainApp extends Application {
    private StochasticEnvironment environment;
    private PolicyIterationAgent agent;
    private Canvas canvas;
    private final Label status = new Label("Готово. Настройте поле и найдите оптимальную стратегию.");
    private final Label episodeLabel = new Label("Эпизод: 0 / 0");
    private final Label statsLabel = new Label("Успехи: 0 | Неудачи: 0\nСредняя награда: 0.00");
    private final TextField gammaField = new TextField("0.90");
    private final TextField widthField = new TextField("3");
    private final TextField heightField = new TextField("4");
    private final TextField episodesField = new TextField("20");
    private final Slider speedSlider = new Slider(1, 10, 2);
    private final Label speedLabel = new Label("Скорость: 2 шага/с");
    private Timeline timeline;
    private State current;
    private boolean learned;
    private boolean paused;
    private boolean awaitingNextEpisode;
    private int episodeTarget, episodeNumber, stepInEpisode, wins, losses;
    private double totalReward, currentReward;
    private static final int MAX_STEPS_PER_EPISODE = 300;

    @Override public void start(Stage stage) {
        environment = new StochasticEnvironment(3, 4);
        agent = new PolicyIterationAgent(environment, 0.90);
        current = environment.start();
        canvas = new Canvas(660, 590);

        Button create = new Button("Применить размер поля");
        Button solve = new Button("Найти оптимальную стратегию");
        Button move = new Button("Сделать шаг");
        Button run = new Button("Запустить эпизоды");
        Button pause = new Button("Пауза");
        Button resume = new Button("Продолжить");
        Button reset = new Button("Сброс");

        for (Button b : new Button[]{create, solve, move, run, pause, resume, reset})
            b.setMaxWidth(Double.MAX_VALUE);

        speedSlider.setShowTickLabels(true);
        speedSlider.setShowTickMarks(true);
        speedSlider.setMajorTickUnit(1);
        speedSlider.setMinorTickCount(0);
        speedSlider.setBlockIncrement(1);
        speedSlider.setSnapToTicks(true);
        speedSlider.valueProperty().addListener((obs, oldValue, newValue) -> {
            int speed = newValue.intValue();
            speedLabel.setText("Скорость: " + speed + " шаг/с");
            if (timeline != null) {
                boolean wasPaused = paused;
                timeline.stop();
                timeline = createEpisodeTimeline();
                if (wasPaused) timeline.pause();
                else timeline.play();
            }
        });

        create.setOnAction(e -> recreateEnvironment());
        solve.setOnAction(e -> solve());
        move.setOnAction(e -> singleStep());
        run.setOnAction(e -> startEpisodes());
        pause.setOnAction(e -> pause());
        resume.setOnAction(e -> resume());
        reset.setOnAction(e -> reset());

        VBox controls = new VBox(9,
            new Label("Параметры среды"),
            new Label("Ширина поля:"), widthField,
            new Label("Высота поля:"), heightField,
            create,
            new Separator(),
            new Label("Коэффициент дисконтирования γ:"), gammaField,
            new Label("Количество эпизодов:"), episodesField,
            new Label("Скорость движения:"), speedSlider, speedLabel,
            solve, move, run, pause, resume, reset,
            new Separator(),
            episodeLabel, statsLabel,
            new Separator(),
            new Label("Вероятности перехода:"),
            new Label("• выбранное направление — 0,8"),
            new Label("• отклонение в сторону — 0,1 + 0,1"),
            new Separator(),
            new Label("Обозначения:"),
            new Label("🟢 Агент  ★ Цель: +1"),
            new Label("✖ Опасная клетка: −1"),
            new Label("Стрелки — оптимальная стратегия"),
            new Label("Числа — полезность состояния")
        );
        controls.setPadding(new Insets(18));
        controls.setPrefWidth(270);
        controls.setStyle("-fx-background-color: #f3f5f8;");
        ScrollPane scroll = new ScrollPane(controls);
        scroll.setFitToWidth(true);
        scroll.setPrefWidth(285);

        BorderPane root = new BorderPane();
        root.setCenter(canvas);
        root.setRight(scroll);
        BorderPane.setMargin(canvas, new Insets(12));
        root.setBottom(status);
        BorderPane.setMargin(status, new Insets(8, 16, 14, 16));
        draw();

        stage.setTitle("Движение агента в стохастической среде");
        stage.setScene(new Scene(root, 1030, 720));
        stage.setMinWidth(900); stage.setMinHeight(650);
        stage.show();
    }

    private void recreateEnvironment() {
        stopRun();
        try {
            int w = Integer.parseInt(widthField.getText().trim());
            int h = Integer.parseInt(heightField.getText().trim());
            if (w < 3 || h < 3 || w > 8 || h > 8) throw new NumberFormatException();
            environment = new StochasticEnvironment(w, h);
            current = environment.start();
            learned = false;
            wins = losses = episodeNumber = stepInEpisode = 0;
            totalReward = 0;
            currentReward = environment.reward(current);
            updateStats();
            status.setText("Создано поле " + w + " × " + h + ". Найдите оптимальную стратегию.");
            draw();
        } catch (NumberFormatException ex) {
            status.setText("Размеры поля должны быть целыми числами от 3 до 8.");
        }
    }

    private boolean ensureLearned() {
        if (learned) return true;
        return solve();
    }

    private boolean solve() {
        stopRun();
        double gamma;
        try {
            gamma = Double.parseDouble(gammaField.getText().trim().replace(',', '.'));
            if (gamma < 0 || gamma >= 1) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            status.setText("Введите γ в диапазоне от 0 до 1 (1 не включается).");
            return false;
        }
        agent = new PolicyIterationAgent(environment, gamma);
        agent.improveUntilStable();
        learned = true;
        current = environment.start();
        status.setText("Оптимальная стратегия рассчитана. Можно запускать эпизоды.");
        draw();
        return true;
    }

    private void singleStep() {
        if (!ensureLearned()) return;
        if (environment.isTerminal(current)) {
            status.setText("Эпизод завершён. Нажмите «Сброс» или запустите эпизоды.");
            return;
        }
        performStep();
    }

    private void performStep() {
        Action action = agent.actionFor(current);
        State before = current;
        current = environment.step(current, action);
        stepInEpisode++;
        currentReward += environment.reward(current);
        status.setText("Действие " + action.symbol() + ": " + before + " → " + current
            + (environment.isGoal(current) ? " — цель достигнута (+1)!"
            : environment.isPit(current) ? " — опасная клетка (−1)!" : ""));
        draw();
        if (environment.isTerminal(current) || stepInEpisode >= MAX_STEPS_PER_EPISODE) finishEpisode();
    }

    private void startEpisodes() {
        if (!ensureLearned()) return;
        try {
            episodeTarget = Integer.parseInt(episodesField.getText().trim());
            if (episodeTarget < 1 || episodeTarget > 50) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            status.setText("Количество эпизодов должно быть от 1 до 50.");
            return;
        }
        stopRun();
        episodeNumber = 0;
        wins = losses = 0;
        totalReward = 0;
        currentReward = 0;
        stepInEpisode = 0;
        current = environment.start();
        currentReward = environment.reward(current);
        paused = false;
        awaitingNextEpisode = false;
        updateStats();
        timeline = createEpisodeTimeline();
        timeline.play();
        status.setText("Выполняются эпизоды. Агент движется с учётом случайных переходов.");
    }

    private Timeline createEpisodeTimeline() {
        double stepsPerSecond = speedSlider.getValue();
        Timeline result = new Timeline(new KeyFrame(
            Duration.millis(1000.0 / stepsPerSecond), e -> episodeTick()));
        result.setCycleCount(Timeline.INDEFINITE);
        return result;
    }

    private void episodeTick() {
        if (episodeNumber >= episodeTarget) {
            stopRun();
            status.setText("Все эпизоды завершены.");
            return;
        }
        if (awaitingNextEpisode) {
            current = environment.start();
            stepInEpisode = 0;
            currentReward = environment.reward(current);
            awaitingNextEpisode = false;
            draw();
            status.setText("Эпизод " + (episodeNumber + 1) + " начался.");
            return;
        }
        if (environment.isTerminal(current)) {
            finishEpisode();
            return;
        }
        performStep();
    }

    private void finishEpisode() {
        boolean success = environment.isGoal(current);
        if (success) wins++; else losses++;
        totalReward += currentReward;
        episodeNumber++;
        updateStats();

        if (episodeNumber >= episodeTarget) {
            stopRun();
            status.setText("Все эпизоды завершены. Успехов: " + wins + ", неудач: " + losses + ".");
        } else if (timeline != null) {
            // Оставляем агента на конечной клетке до следующего такта,
            // чтобы пользователь успел увидеть достижение цели или опасности.
            awaitingNextEpisode = true;
            status.setText(success
                ? "Эпизод завершён: агент достиг цели (+1). Следующий эпизод начнётся автоматически."
                : "Эпизод завершён: агент попал в опасную клетку (−1). Следующий эпизод начнётся автоматически.");
        } else {
            status.setText(success
                ? "Эпизод завершён: агент находится на цели (+1)."
                : "Эпизод завершён: агент находится в опасной клетке (−1).");
        }
    }

    private void pause() {
        if (timeline != null) {
            timeline.pause();
            paused = true;
            status.setText("Пауза. Нажмите «Продолжить», чтобы возобновить эпизоды.");
        }
    }

    private void resume() {
        if (timeline != null && paused) {
            timeline.play();
            paused = false;
            status.setText("Выполнение эпизодов продолжено.");
        }
    }

    private void stopRun() {
        if (timeline != null) timeline.stop();
        timeline = null;
        paused = false;
    }

    private void reset() {
        stopRun();
        current = environment.start();
        awaitingNextEpisode = false;
        episodeNumber = stepInEpisode = 0;
        wins = losses = 0;
        totalReward = 0;
        currentReward = environment.reward(current);
        updateStats();
        status.setText("Агент возвращён в начальную позицию. Статистика сброшена, стратегия сохранена.");
        draw();
    }

    private void updateStats() {
        episodeLabel.setText("Эпизод: " + episodeNumber + " / " + episodeTarget);
        double avg = episodeNumber == 0 ? 0 : totalReward / episodeNumber;
        statsLabel.setText(String.format("Успехи: %d | Неудачи: %d\nСредняя награда: %.3f", wins, losses, avg));
    }

    private void draw() {
        GraphicsContext g = canvas.getGraphicsContext2D();
        double cw = canvas.getWidth(), ch = canvas.getHeight();
        g.setFill(Color.WHITE); g.fillRect(0, 0, cw, ch);
        int w = environment.width(), h = environment.height();
        double margin = 35;
        double cell = Math.min((cw - margin * 2) / w, (ch - margin * 2 - 60) / h);
        cell = Math.min(cell, 135);
        double gridW = cell * w, gridH = cell * h;
        double left = Math.max(margin, (cw - gridW) / 2);
        double top = Math.max(45, (ch - gridH) / 2);
        g.setFill(Color.BLACK); g.setFont(Font.font("Arial", 16));
        g.fillText("Стохастическая среда " + w + " × " + h, left, top - 18);

        for (int y = 1; y <= h; y++) {
            for (int x = 1; x <= w; x++) {
                State s = new State(x, y);
                double px = left + (x - 1) * cell, py = top + (y - 1) * cell;
                if (environment.isGoal(s)) g.setFill(Color.web("#b8e6c1"));
                else if (environment.isPit(s)) g.setFill(Color.web("#f2b8b8"));
                else if (learned) {
                    double u = agent.utility(s);
                    double t = Math.max(0, Math.min(1, (u + 1.0) / 2.0));
                    g.setFill(Color.color(0.94 - 0.35*t, 0.95 - 0.08*t, 0.98 - 0.35*t));
                } else g.setFill(Color.web("#f1f4f8"));
                g.fillRoundRect(px, py, cell, cell, 10, 10);
                g.setStroke(Color.web("#536273")); g.setLineWidth(1.3);
                g.strokeRoundRect(px, py, cell, cell, 10, 10);

                if (environment.isGoal(s)) {
                    g.setFill(Color.web("#14532d")); g.setFont(Font.font("Arial", Math.max(13, cell*0.19)));
                    g.fillText("★ +1", px + cell*0.25, py + cell*0.43);
                    g.setFont(Font.font("Arial", Math.max(9, cell*0.09))); g.fillText("ЦЕЛЬ", px + cell*0.35, py + cell*0.65);
                } else if (environment.isPit(s)) {
                    g.setFill(Color.web("#991b1b")); g.setFont(Font.font("Arial", Math.max(13, cell*0.19)));
                    g.fillText("✖ −1", px + cell*0.25, py + cell*0.43);
                    g.setFont(Font.font("Arial", Math.max(9, cell*0.09))); g.fillText("ОПАСНОСТЬ", px + cell*0.12, py + cell*0.65);
                } else {
                    g.setFill(Color.web("#64748b")); g.setFont(Font.font("Arial", Math.max(9, cell*0.09)));
                    g.fillText("(" + x + ", " + y + ")", px + 6, py + 15);
                    if (learned) {
                        Action a = agent.actionFor(s);
                        g.setFill(Color.web("#2563eb")); g.setFont(Font.font("Arial", Math.max(18, cell*0.27)));
                        g.fillText(a.symbol(), px + cell*0.43, py + cell*0.55);
                        g.setFill(Color.web("#334155")); g.setFont(Font.font("Arial", Math.max(9, cell*0.09)));
                        g.fillText(String.format("U=%.2f", agent.utility(s)), px + cell*0.30, py + cell*0.83);
                    }
                }
            }
        }
        double ax = left + (current.x() - 1) * cell;
        double ay = top + (current.y() - 1) * cell;
        g.setFill(Color.web("#16a34a"));
        double dot = Math.max(22, cell*0.29);
        g.fillOval(ax + (cell-dot)/2, ay + (cell-dot)/2, dot, dot);
        g.setFill(Color.WHITE); g.setFont(Font.font("Arial", Math.max(12, cell*0.13)));
        g.fillText("A", ax + cell*0.44, ay + cell*0.58);
        g.setFill(Color.web("#334155")); g.setFont(Font.font("Arial", 12));
        g.fillText("Вероятности перехода: 0,8 / 0,1 / 0,1", left, top + gridH + 22);
    }

    @Override public void stop() { stopRun(); }
    public static void main(String[] args) { launch(args); }
}
