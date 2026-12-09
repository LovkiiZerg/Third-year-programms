package org.example;
import java.util.*;import java.util.function.Consumer;
public class AntColony {
 public record Snapshot(int iteration,double bestLength,List<Integer> bestRoute,double[][] pheromones){}
 private final Graph graph;private final int antCount;private final double alpha,beta,rho,q;private final Random random;
 private List<Integer> bestRoute=List.of();private double bestLength=Double.POSITIVE_INFINITY;
 public AntColony(Graph g,int ants,double alpha,double beta,double rho,double q,long seed){
  graph=g;antCount=ants;this.alpha=alpha;this.beta=beta;this.rho=rho;this.q=q;random=new Random(seed);
 }
 public void run(int iterations,Consumer<Snapshot> listener){
  for(int it=1;it<=iterations;it++){
   List<Ant> ants=createAnts();
   for(Ant ant:ants){buildTour(ant,it==1);if(ant.getLength()<bestLength){bestLength=ant.getLength();bestRoute=ant.getRoute();}}
   updatePheromones(ants);
   if(listener!=null)listener.accept(new Snapshot(it,bestLength,bestRoute,copyPheromones()));
  }
 }
 private List<Ant> createAnts(){
  List<Integer> starts=new ArrayList<>();for(int i=0;i<graph.size();i++)starts.add(i);Collections.shuffle(starts,random);
  List<Ant> ants=new ArrayList<>();for(int i=0;i<antCount;i++)ants.add(new Ant(starts.get(i%starts.size()),graph.size()));return ants;
 }
 private void buildTour(Ant ant,boolean firstIteration){
  while(!ant.allVisited()){
   int cur=ant.getCurrentNode();
   // В первой итерации выбор случайный: все рёбра имеют одинаковый стартовый феромон.
   int next=firstIteration?chooseRandomUnvisited(ant):chooseNext(ant,cur);
   ant.visit(next,graph.getEdge(cur,next).getDistance());
  }
  int last=ant.getCurrentNode();ant.closeTour(graph.getEdge(last,ant.getStartNode()).getDistance());
 }
 private int chooseRandomUnvisited(Ant ant){
  List<Integer> available=new ArrayList<>();
  for(int i=0;i<graph.size();i++)if(!ant.hasVisited(i))available.add(i);
  return available.get(random.nextInt(available.size()));
 }
 private int chooseNext(Ant ant,int current){
  double[] weights=new double[graph.size()];double sum=0;
  for(int j=0;j<graph.size();j++)if(!ant.hasVisited(j)){
   Edge e=graph.getEdge(current,j);weights[j]=Math.pow(Math.max(e.getPheromone(),1e-10),alpha)*Math.pow(1/e.getDistance(),beta);sum+=weights[j];
  }
  double threshold=random.nextDouble()*sum,cumulative=0;
  for(int j=0;j<weights.length;j++){cumulative+=weights[j];if(weights[j]>0&&threshold<=cumulative)return j;}
  for(int j=0;j<weights.length;j++)if(!ant.hasVisited(j))return j;
  throw new IllegalStateException("Нет доступной вершины.");
 }
 private void updatePheromones(List<Ant> ants){
  for(int i=0;i<graph.size();i++)for(int j=i+1;j<graph.size();j++){
   Edge e=graph.getEdge(i,j);e.setPheromone(e.getPheromone()*(1-rho));
  }
  for(Ant ant:ants){double deposit=q/ant.getLength();List<Integer> route=ant.getRoute();
   for(int k=0;k<route.size()-1;k++){Edge e=graph.getEdge(route.get(k),route.get(k+1));e.setPheromone(e.getPheromone()+deposit);}
  }
 }
 private double[][] copyPheromones(){
  double[][] p=new double[graph.size()][graph.size()];
  for(int i=0;i<graph.size();i++)for(int j=0;j<graph.size();j++)if(graph.getEdge(i,j)!=null)p[i][j]=graph.getEdge(i,j).getPheromone();
  return p;
 }
}
