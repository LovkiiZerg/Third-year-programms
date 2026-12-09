package org.example;
import javafx.application.*;import javafx.animation.*;import javafx.concurrent.Task;import javafx.geometry.*;import javafx.scene.*;import javafx.scene.canvas.*;
import javafx.scene.control.*;import javafx.scene.layout.*;import javafx.scene.paint.Color;import javafx.scene.text.Font;import javafx.stage.Stage;import javafx.util.Duration;
import java.util.List;
public class MainApp extends Application {
 private final Canvas canvas=new Canvas(800,600);
 private final Label status=new Label("Создайте граф и запустите алгоритм."),iterationLabel=new Label("Итерация: 0"),lengthLabel=new Label("Длина: —"),routeLabel=new Label("Маршрут: —");
 private final Spinner<Integer> cities=new Spinner<>(4,25,10),ants=new Spinner<>(1,100,20),iterations=new Spinner<>(1,10000,300,100);
 private final Spinner<Double> alpha=new Spinner<>(.1,5.,1.,.1),beta=new Spinner<>(.1,8.,3.,.1),rho=new Spinner<>(.01,.99,.5,.01),q=new Spinner<>(1.,1000.,100.,10.);
 private Graph graph;private double[][] pheromones;private List<Integer> bestRoute=List.of();private boolean running;
 private Timeline antAnimation;
 private int animationSegment;
 private double animationProgress;
 private double animatedAntX, animatedAntY;
 private boolean showAnimatedAnt;
 @Override public void start(Stage stage){
  Button generate=new Button("Создать новый граф"),run=new Button("Запустить алгоритм"),reset=new Button("Сбросить");
  generate.setMaxWidth(Double.MAX_VALUE);run.setMaxWidth(Double.MAX_VALUE);reset.setMaxWidth(Double.MAX_VALUE);
  generate.setOnAction(e->{if(!running)createGraph();});reset.setOnAction(e->{if(!running)createGraph();});
  run.setOnAction(e->{if(!running)startAlgorithm();});
  GridPane grid=new GridPane();grid.setHgap(8);grid.setVgap(9);grid.setPadding(new Insets(10));
  add(grid,0,"Количество городов",cities);add(grid,1,"Количество муравьёв",ants);add(grid,2,"Итерации",iterations);
  add(grid,3,"Влияние феромона α",alpha);add(grid,4,"Влияние расстояния β",beta);add(grid,5,"Испарение ρ",rho);add(grid,6,"Количество феромона Q",q);
  VBox panel=new VBox(12,new Label("Параметры алгоритма"),grid,generate,run,reset,new Separator(),iterationLabel,lengthLabel,routeLabel,status);
  panel.setPadding(new Insets(14));panel.setPrefWidth(300);panel.setStyle("-fx-background-color:#f1f4f8;");
  BorderPane root=new BorderPane();root.setCenter(canvas);root.setRight(panel);BorderPane.setMargin(canvas,new Insets(10));
  createGraph();stage.setTitle("Муравьиный алгоритм — задача коммивояжёра");stage.setScene(new Scene(root,1140,660));stage.setMinWidth(950);stage.show();
 }
 private void add(GridPane g,int row,String name,Spinner<?> s){s.setEditable(true);s.setPrefWidth(95);g.add(new Label(name),0,row);g.add(s,1,row);}
 private void createGraph(){
  if(antAnimation!=null){antAnimation.stop();antAnimation=null;}
  showAnimatedAnt=false;
  graph=new Graph(cities.getValue(),System.nanoTime());pheromones=new double[graph.size()][graph.size()];
  for(int i=0;i<graph.size();i++)for(int j=0;j<graph.size();j++)if(graph.getEdge(i,j)!=null)pheromones[i][j]=1;
  bestRoute=List.of();iterationLabel.setText("Итерация: 0");lengthLabel.setText("Длина: —");routeLabel.setText("Маршрут: —");status.setText("Граф готов.");draw();
 }
 private void startAlgorithm(){
  // Если пользователь запускает алгоритм повторно во время анимации,
  // сначала останавливаем старую анимацию, чтобы два процесса не меняли Canvas одновременно.
  if(antAnimation!=null){antAnimation.stop();antAnimation=null;}
  showAnimatedAnt=false;
  animationSegment=0;
  animationProgress=0;
  bestRoute=List.of();
  routeLabel.setText("Маршрут: —");
  lengthLabel.setText("Длина: —");
  draw();

  running=true;status.setText("Алгоритм выполняется...");
  AntColony colony=new AntColony(graph,ants.getValue(),alpha.getValue(),beta.getValue(),rho.getValue(),q.getValue(),System.nanoTime());
  Task<Void> task=new Task<>(){
   @Override protected Void call(){colony.run(iterations.getValue(),s->Platform.runLater(()->{
    bestRoute=s.bestRoute();pheromones=s.pheromones();iterationLabel.setText("Итерация: "+s.iteration());
    lengthLabel.setText(String.format("Длина: %.2f",s.bestLength()));routeLabel.setText("Маршрут: "+format(bestRoute));draw();
   }));return null;}
  };
  task.setOnSucceeded(e->{
   running=false;
   status.setText("Алгоритм завершён. Демонстрация лучшего маршрута...");
   startBestRouteAnimation();
  });
  task.setOnFailed(e->{running=false;status.setText("Ошибка: "+task.getException().getMessage());});
  Thread t=new Thread(task,"ant-colony-worker");t.setDaemon(true);t.start();
 }
 private String format(List<Integer> route){if(route.isEmpty())return "—";StringBuilder b=new StringBuilder();for(int i=0;i<route.size();i++){if(i>0)b.append(" → ");b.append(route.get(i)+1);}return b.toString();}
 private void startBestRouteAnimation(){
  if(antAnimation!=null){antAnimation.stop();antAnimation=null;}
  if(bestRoute==null||bestRoute.size()<2){
   status.setText("Алгоритм завершён, маршрут не найден.");
   return;
  }
  animationSegment=0;
  animationProgress=0;
  Node first=graph.getNode(bestRoute.get(0));
  animatedAntX=first.getX();
  animatedAntY=first.getY();
  showAnimatedAnt=true;
  draw();

  antAnimation=new Timeline(new KeyFrame(Duration.millis(25),event->{
   if(animationSegment>=bestRoute.size()-1){
    antAnimation.stop();
    status.setText("Анимация завершена. Муравей прошёл лучший маршрут.");
    return;
   }
   Node from=graph.getNode(bestRoute.get(animationSegment));
   Node to=graph.getNode(bestRoute.get(animationSegment+1));
   animationProgress+=0.035;
   if(animationProgress>=1.0){
    animationSegment++;
    animationProgress=0;
    if(animationSegment>=bestRoute.size()-1){
     animatedAntX=to.getX();
     animatedAntY=to.getY();
     draw();
     antAnimation.stop();
     status.setText("Анимация завершена. Муравей прошёл лучший маршрут.");
     return;
    }
    from=graph.getNode(bestRoute.get(animationSegment));
    to=graph.getNode(bestRoute.get(animationSegment+1));
   }
   animatedAntX=from.getX()+(to.getX()-from.getX())*animationProgress;
   animatedAntY=from.getY()+(to.getY()-from.getY())*animationProgress;
   draw();
  }));
  antAnimation.setCycleCount(Animation.INDEFINITE);
  antAnimation.play();
 }

 private void draw(){
  GraphicsContext gc=canvas.getGraphicsContext2D();gc.setFill(Color.WHITE);gc.fillRect(0,0,800,600);
  double max=1;for(int i=0;i<graph.size();i++)for(int j=i+1;j<graph.size();j++)max=Math.max(max,pheromones[i][j]);
  for(int i=0;i<graph.size();i++)for(int j=i+1;j<graph.size();j++){
   Node a=graph.getNode(i),b=graph.getNode(j);double intensity=pheromones[i][j]/max;
   gc.setStroke(Color.rgb(110,125,145,.16+intensity*.55));gc.setLineWidth(.7+intensity*2);gc.strokeLine(a.getX(),a.getY(),b.getX(),b.getY());
   gc.setFill(Color.rgb(80,90,105,.8));gc.setFont(Font.font(9));gc.fillText(String.format("%.0f",graph.getEdge(i,j).getDistance()),(a.getX()+b.getX())/2,(a.getY()+b.getY())/2);
  }
  if(bestRoute.size()>1){gc.setStroke(Color.web("#e4572e"));gc.setLineWidth(4);for(int i=0;i<bestRoute.size()-1;i++){Node a=graph.getNode(bestRoute.get(i)),b=graph.getNode(bestRoute.get(i+1));gc.strokeLine(a.getX(),a.getY(),b.getX(),b.getY());}}
  for(Node n:graph.getNodes()){gc.setFill(Color.web("#2864a5"));gc.fillOval(n.getX()-15,n.getY()-15,30,30);gc.setStroke(Color.WHITE);gc.setLineWidth(2);gc.strokeOval(n.getX()-15,n.getY()-15,30,30);gc.setFill(Color.WHITE);gc.setFont(Font.font(12));gc.fillText(""+(n.getId()+1),n.getX()-4,n.getY()+4);}
  gc.setFill(Color.DARKSLATEGRAY);gc.setFont(Font.font(12));gc.fillText("Числа на рёбрах — расстояния; толщина линий показывает интенсивность феромона.",12,580);

  // Тёмный круг с буквой A показывает текущее положение анимированного муравья.
  if(showAnimatedAnt){
   gc.setFill(Color.web("#222222"));
   gc.fillOval(animatedAntX-10,animatedAntY-10,20,20);
   gc.setStroke(Color.WHITE);
   gc.setLineWidth(1.5);
   gc.strokeOval(animatedAntX-10,animatedAntY-10,20,20);
   gc.setFill(Color.WHITE);
   gc.setFont(Font.font("System",11));
   gc.fillText("A",animatedAntX-3.5,animatedAntY+4);
  }
 }
 public static void main(String[] args){launch(args);}
}
