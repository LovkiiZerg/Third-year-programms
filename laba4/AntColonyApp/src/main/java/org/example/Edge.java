package org.example;
public class Edge {
 private final int from,to; private final double distance; private double pheromone;
 public Edge(int from,int to,double distance,double pheromone){this.from=from;this.to=to;this.distance=distance;this.pheromone=pheromone;}
 public int getFrom(){return from;} public int getTo(){return to;} public double getDistance(){return distance;}
 public double getPheromone(){return pheromone;} public void setPheromone(double value){pheromone=value;}
}
