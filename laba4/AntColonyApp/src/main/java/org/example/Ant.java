package org.example;
import java.util.*;
public class Ant {
 private final int start; private final List<Integer> route=new ArrayList<>(); private final boolean[] visited; private double length;
 public Ant(int start,int n){this.start=start;visited=new boolean[n];route.add(start);visited[start]=true;}
 public int getStartNode(){return start;} public int getCurrentNode(){return route.get(route.size()-1);}
 public boolean hasVisited(int i){return visited[i];}
 public boolean allVisited(){for(boolean b:visited)if(!b)return false;return true;}
 public void visit(int node,double distance){route.add(node);visited[node]=true;length+=distance;}
 public void closeTour(double distance){route.add(start);length+=distance;}
 public double getLength(){return length;} public List<Integer> getRoute(){return List.copyOf(route);}
}
