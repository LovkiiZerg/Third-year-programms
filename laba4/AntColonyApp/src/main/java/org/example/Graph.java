package org.example;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class Graph {
    private static final double CANVAS_WIDTH = 800;
    private static final double CANVAS_HEIGHT = 600;
    private static final double MARGIN = 55;
    private static final double MIN_NODE_DISTANCE = 68;

    private final List<Node> nodes = new ArrayList<>();
    private final Edge[][] edges;

    public Graph(int count, long seed) {
        if (count < 4) {
            throw new IllegalArgumentException("Нужно не менее 4 городов.");
        }

        Random random = new Random(seed);

        // Города случайно распределяются по всей площади, а не по окружности.
        // Минимальное расстояние между точками помогает избежать наложения вершин.
        List<double[]> positions = generatePositions(count, random);

        for (int i = 0; i < count; i++) {
            double[] point = positions.get(i);
            nodes.add(new Node(i, point[0], point[1]));
        }

        // Полный неориентированный граф: каждая пара городов соединена дорогой.
        edges = new Edge[count][count];
        for (int i = 0; i < count; i++) {
            for (int j = i + 1; j < count; j++) {
                Node a = nodes.get(i);
                Node b = nodes.get(j);
                double distance = Math.hypot(a.getX() - b.getX(), a.getY() - b.getY());
                Edge edge = new Edge(i, j, distance, 1.0);
                edges[i][j] = edge;
                edges[j][i] = edge;
            }
        }
    }

    private List<double[]> generatePositions(int count, Random random) {
        List<double[]> result = new ArrayList<>();
        double minX = MARGIN;
        double maxX = CANVAS_WIDTH - MARGIN;
        double minY = MARGIN;
        double maxY = CANVAS_HEIGHT - MARGIN;

        for (int i = 0; i < count; i++) {
            double x = 0;
            double y = 0;
            boolean accepted = false;

            // Несколько попыток найти свободное место рядом с уже созданными городами.
            for (int attempt = 0; attempt < 1500; attempt++) {
                x = minX + random.nextDouble() * (maxX - minX);
                y = minY + random.nextDouble() * (maxY - minY);

                boolean farEnough = true;
                for (double[] point : result) {
                    if (Math.hypot(x - point[0], y - point[1]) < MIN_NODE_DISTANCE) {
                        farEnough = false;
                        break;
                    }
                }

                if (farEnough) {
                    accepted = true;
                    break;
                }
            }

            // При большом количестве городов допускаем меньший промежуток,
            // чтобы генерация всегда могла завершиться.
            if (!accepted) {
                x = minX + random.nextDouble() * (maxX - minX);
                y = minY + random.nextDouble() * (maxY - minY);
            }

            result.add(new double[]{x, y});
        }

        return result;
    }

    public int size() {
        return nodes.size();
    }

    public Node getNode(int index) {
        return nodes.get(index);
    }

    public List<Node> getNodes() {
        return Collections.unmodifiableList(nodes);
    }

    public Edge getEdge(int from, int to) {
        return edges[from][to];
    }
}
