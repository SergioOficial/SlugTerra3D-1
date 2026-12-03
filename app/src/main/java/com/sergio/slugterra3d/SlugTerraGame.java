package com.sergio.slugterra3d;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g3d.*;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ScreenUtils;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.Inet4Address;
import java.util.Enumeration;

public class SlugTerraGame extends ApplicationAdapter {
    private ModelBatch models;
    private ModelBuilder builder;
    private Environment environment;
    private PerspectiveCamera camera;
    private final Array<Model> owned = new Array<>();
    private final Array<ModelInstance> world = new Array<>();
    private final Array<Slug> slugs = new Array<>();
    private Model[] slugModels;
    private SpriteBatch batch;
    private ShapeRenderer shapes;
    private BitmapFont font;
    private float yaw = 0, pitch = -7, health = 100;
    private float px = 0, pz = 7, speed = 5.2f;
    private float moveX, moveY, lookX, lookY;
    private boolean moving, looking, inventory, menu = true, customizing = false, lanMenu = false, credits = false;
    private volatile boolean lanRunning = false;
    private volatile String lanStatus = "Desconectado";
    private volatile float remoteX = 0, remoteZ = 0;
    private Thread lanThread;
    private ServerSocket lanServer;
    private Socket lanSocket;
    private Model remoteModel;
    private int fire = 2, water = 1, energy = 0, captured = 0, quest = 0;
    private String shirt = "AZUL";
    private int shirtIndex = 0;
    private long saveTime = 0;
    private static class Slug { Vector3 p; int kind; boolean alive=true; Model model; Slug(float x,float z,int k,Model m){p=new Vector3(x,.45f,z);kind=k;model=m;} }

    @Override public void create() {
        Gdx.graphics.setVSync(true);
        models = new ModelBatch(); builder = new ModelBuilder();
        batch = new SpriteBatch(); shapes = new ShapeRenderer(); font = new BitmapFont();
        font.getData().setScale(1.15f);
        environment = new Environment();
        environment.set(new ColorAttribute(ColorAttribute.AmbientLight, .55f,.62f,.60f,1));
        environment.add(new DirectionalLight().set(.65f,.72f,.68f,-.5f,-1,-.3f));
        camera = new PerspectiveCamera(72, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        camera.near=.1f; camera.far=140;
        buildWorld(); remoteModel=makeSphere(.62f,new Color(.2f,.85f,1f,1),true); load();
        Gdx.input.setInputProcessor(new InputAdapter() {
            @Override public boolean touchDown(int x,int y,int pointer,int button) {
                float sy=Gdx.graphics.getHeight()-y, w=Gdx.graphics.getWidth(), h=Gdx.graphics.getHeight();
                if(menu) { if(credits) { if(sy<h*.25f) credits=false; return true; } if(lanMenu) { if(sy>h*.48f) startLanHost(); else if(sy>h*.27f) joinLan(); else { lanMenu=false; } return true; } if(customizing) { if(sy>h*.30f && sy<h*.60f) { shirtIndex=(shirtIndex+1)%6; save(); } else { customizing=false; } } else if(sy>h*.27f && sy<h*.48f) { menu=false; } else if(sy<h*.27f && sy>h*.12f) { newGame(); menu=false; } else if(sy>h*.48f && sy<h*.62f) { customizing=true; } else if(sy>=h*.05f && sy<h*.12f) { lanMenu=true; } else if(sy>=h*.05f && sy<h*.12f) { credits=true; } return true; }
                if(inventory) { if(sy>h*.78f) inventory=false; else if(sy>h*.55f) { fire=Math.max(0,fire-1); water++; save(); } return true; }
                if(x<w*.34f && sy<h*.52f) { moving=true; moveX=x; moveY=sy; }
                else if(x>w*.70f && sy<h*.52f) { looking=true; lookX=x; lookY=sy; }
                else if(x>w*.78f && sy>h*.52f) {
                    if(sy>h*.80f) inventory=true;
                    else if(sy>h*.66f) jump();
                    else if(sy>h*.52f) captureOrFire();
                }
                return true;
            }
            @Override public boolean touchDragged(int x,int y,int pointer) {
                float sy=Gdx.graphics.getHeight()-y;
                if(moving){moveX=x;moveY=sy;}
                if(looking){yaw+=(x-lookX)*.22f; pitch=MathUtils.clamp(pitch+(sy-lookY)*.18f,-65,55);lookX=x;lookY=sy;}
                return true;
            }
            @Override public boolean touchUp(int x,int y,int pointer,int button){moving=false;looking=false;return true;}
            @Override public boolean keyDown(int key){if(key==Input.Keys.ESCAPE||key==Input.Keys.BACK){menu=true;return true;}return false;}
        });
    }

    private Model makeBox(float w,float h,float d, Color c, boolean lit) {
        Material m=new Material(ColorAttribute.createDiffuse(c));
        if(lit)m.set(ColorAttribute.createEmissive(c.cpy().mul(.45f)));
        Model model=builder.createBox(w,h,d,m,VertexAttributes.Usage.Position|VertexAttributes.Usage.Normal);
        owned.add(model); return model;
    }
    private Model makeSphere(float r, Color c, boolean glow) {
        Material m=new Material(ColorAttribute.createDiffuse(c));
        if(glow)m.set(ColorAttribute.createEmissive(c.cpy().mul(.8f)));
        Model model=builder.createSphere(r*2,r*2,r*2,20,16,m,VertexAttributes.Usage.Position|VertexAttributes.Usage.Normal);
        owned.add(model); return model;
    }
    private void add(Model m,float x,float y,float z){ModelInstance i=new ModelInstance(m);i.transform.setToTranslation(x,y,z);world.add(i);}
    private void buildWorld() {
        add(makeBox(100,1,100,new Color(.16f,.27f,.21f,1),false),0,-.55f,0);
        add(makeBox(100,1,100,new Color(.08f,.12f,.13f,1),false),0,22,0);
        Model trunk=makeBox(.65f,6,.65f,new Color(.30f,.20f,.12f,1),false);
        Model[] crowns={makeSphere(2,new Color(.10f,.36f,.24f,1),false),makeSphere(2.3f,new Color(.15f,.43f,.30f,1),false)};
        Model[] lights={makeSphere(.35f,Color.CYAN,true),makeSphere(.3f,new Color(.72f,.35f,1,1),true),makeSphere(.32f,new Color(1,.35f,.55f,1),true)};
        for(int i=0;i<55;i++){float x=MathUtils.random(-43,43),z=MathUtils.random(-43,43);if(x*x+z*z<90)continue;add(trunk,x,2.5f,z);add(crowns[i%2],x,6.1f,z);}
        for(int i=0;i<85;i++){float x=MathUtils.random(-45,45),z=MathUtils.random(-45,45);add(lights[i%3],x,.35f,z);}
        add(makeBox(7,.12f,65,new Color(.02f,.25f,.38f,1),true),28,-.25f,-8);
        Model[] slugModels={makeSphere(.48f,new Color(1,.30f,.17f,1),true),makeSphere(.48f,new Color(.15f,.78f,.95f,1),true),makeSphere(.48f,new Color(.66f,.35f,1,1),true)};
        this.slugModels=slugModels;
        for(int i=0;i<9;i++){int k=i%3;float x=MathUtils.random(-35,35),z=MathUtils.random(-35,35);slugs.add(new Slug(x,z,k,slugModels[k]));}
    }
    private void load(){Preferences p=Gdx.app.getPreferences("slugterra");fire=p.getInteger("fire",2);water=p.getInteger("water",1);energy=p.getInteger("energy",0);captured=p.getInteger("captured",0);quest=p.getInteger("quest",0);shirtIndex=p.getInteger("shirt",0);}
    private void save(){Preferences p=Gdx.app.getPreferences("slugterra");p.putInteger("fire",fire);p.putInteger("water",water);p.putInteger("energy",energy);p.putInteger("captured",captured);p.putInteger("quest",quest);p.putInteger("shirt",shirtIndex);p.flush();}
    private void newGame(){fire=2;water=1;energy=0;captured=0;quest=0;health=100;save();}
    private void jump(){pitch=MathUtils.clamp(pitch+2,-65,55);}
    private void captureOrFire(){
        if(fire+water+energy<=0)return;
        Slug nearest=null;float best=3.2f;
        for(Slug s:slugs)if(s.alive){float d=Vector3.dst(px,0,pz,s.p.x,0,s.p.z);if(d<best){best=d;nearest=s;}}
        if(nearest!=null){nearest.alive=false;captured++;if(nearest.kind==0)fire++;else if(nearest.kind==1)water++;else energy++;quest=Math.min(4,quest+1);save();}
        else {if(fire>0)fire--;else if(water>0)water--;else energy--;save();}
    }
    private void update(float dt){
        if(menu)return;
        float forward=0,side=0;
        if(moving){float dx=moveX-Gdx.graphics.getWidth()*.16f,dy=moveY-Gdx.graphics.getHeight()*.22f;side=MathUtils.clamp(dx/90,-1,1);forward=MathUtils.clamp(dy/90,-1,1);}
        if(Gdx.input.isKeyPressed(Input.Keys.W))forward=1;if(Gdx.input.isKeyPressed(Input.Keys.S))forward=-1;
        if(Gdx.input.isKeyPressed(Input.Keys.A))side=-1;if(Gdx.input.isKeyPressed(Input.Keys.D))side=1;
        float rad=yaw*MathUtils.degreesToRadians;
        px+=(-MathUtils.sin(rad)*forward+MathUtils.cos(rad)*side)*speed*dt;
        pz+=(-MathUtils.cos(rad)*forward-MathUtils.sin(rad)*side)*speed*dt;
        px=MathUtils.clamp(px,-47,47);pz=MathUtils.clamp(pz,-47,47);
        for(Slug s:slugs)if(!s.alive && s.p.y>0){s.p.y=-10;}
        camera.position.set(px,1.65f,pz);
        camera.direction.set(-MathUtils.sin(rad)*MathUtils.cos(pitch*MathUtils.degreesToRadians),MathUtils.sin(pitch*MathUtils.degreesToRadians),-MathUtils.cos(rad)*MathUtils.cos(pitch*MathUtils.degreesToRadians)).nor();
        camera.up.set(Vector3.Y);camera.update();
    }
    @Override public void render(){
        float dt=Math.min(Gdx.graphics.getDeltaTime(),.04f);update(dt);
        ScreenUtils.clear(.025f,.055f,.075f,1,true);
        if(!menu){models.begin(camera);for(ModelInstance i:world)models.render(i,environment);if(lanRunning){ModelInstance other=new ModelInstance(remoteModel);other.transform.setToTranslation(remoteX,.7f,remoteZ);models.render(other,environment);}
            for(Slug s:slugs)if(s.alive){ModelInstance temp=new ModelInstance(s.model);temp.transform.setToTranslation(s.p);models.render(temp,environment);}
            models.end();}
        drawHud();
    }
    private void drawHud(){
        float w=Gdx.graphics.getWidth(),h=Gdx.graphics.getHeight();
        batch.begin();
        if(menu){
            font.getData().setScale(3.0f);font.setColor(.49f,.96f,.83f,1);font.draw(batch,"SLUGTERRA 3D",w*.34f,h*.78f);
            font.getData().setScale(1.35f);font.setColor(Color.WHITE);font.draw(batch,"LA AVENTURA BAJO TIERRA",w*.37f,h*.68f);
            font.getData().setScale(1.05f);
            if(lanMenu){font.draw(batch,"MULTIJUGADOR POR RED LOCAL",w*.34f,h*.78f);font.draw(batch,"CREAR PARTIDA LAN",w*.39f,h*.58f);font.draw(batch,"UNIRSE A UNA PARTIDA LAN",w*.34f,h*.40f);font.draw(batch,"VOLVER",w*.46f,h*.18f);font.draw(batch,lanStatus,w*.40f,h*.10f);}
            else if(credits){font.draw(batch,"CRÉDITOS",w*.44f,h*.78f);font.draw(batch,"Desarrollo: SergioOficial",w*.37f,h*.60f);font.draw(batch,"Motor: LibGDX · Android · Java",w*.34f,h*.48f);font.draw(batch,"Proyecto y diseño del juego: SergioOficial",w*.30f,h*.36f);font.draw(batch,"VOLVER",w*.46f,h*.15f);}
            else if(customizing){font.draw(batch,"PERSONALIZAR EXPLORADOR",w*.35f,h*.53f);}
            else {font.draw(batch,"PERSONALIZAR EXPLORADOR",w*.35f,h*.53f);font.draw(batch,"CONTINUAR AVENTURA",w*.38f,h*.42f);font.draw(batch,"NUEVA PARTIDA",w*.41f,h*.25f);font.draw(batch,"MULTIJUGADOR LAN",w*.40f,h*.16f);font.draw(batch,"CRÉDITOS",w*.45f,h*.07f);}
        }else{
            font.getData().setScale(1.25f);font.setColor(.72f,1,.91f,1);
            String[] missions={"Captura tu primera babosa","Reúne cristales luminosos","Llega al río subterráneo","Captura 3 babosas","Explora libremente"};
            font.draw(batch,"MISIÓN: "+missions[Math.min(quest,4)],22,h-25);
            font.draw(batch,"VIDA "+(int)health+"    CAPTURADAS "+captured,22,h-55);
            font.draw(batch,"FUEGO "+fire+"   AGUA "+water+"   ENERGÍA "+energy,22,h-85);
            if(lanRunning)font.draw(batch,"LAN: "+lanStatus,22,h-115);
            if(inventory){font.draw(batch,"MOCHILA",w*.43f,h*.78f);font.draw(batch,"Babosas: "+captured+"    Fuego: "+fire+"    Agua: "+water+"    Energía: "+energy,w*.30f,h*.65f);font.draw(batch,"TOCA ARRIBA PARA CERRAR",w*.38f,h*.88f);}
        }
        batch.end();
        if(!menu){
            shapes.begin(ShapeRenderer.ShapeType.Line);shapes.setColor(.35f,.92f,.83f,.8f);
            shapes.circle(w*.16f,h*.22f,57);shapes.circle(w*.16f,h*.22f,20);
            shapes.rect(w*.82f,h*.10f,w*.15f,h*.15f);shapes.rect(w*.82f,h*.28f,w*.15f,h*.15f);shapes.rect(w*.82f,h*.46f,w*.15f,h*.15f);
            shapes.end();
            batch.begin();font.setColor(Color.WHITE);font.draw(batch,"MOCHILA",w*.83f,h*.19f);font.draw(batch,"SALTAR",w*.85f,h*.37f);font.draw(batch,"CAPTURAR",w*.83f,h*.55f);batch.end();
        }
    }
    @Override public void resize(int width,int height){camera.viewportWidth=width;camera.viewportHeight=height;camera.update();}
    private void startLanHost(){
        stopLan(); lanStatus="Creando sala...";
        lanThread=new Thread(()->{try{lanServer=new ServerSocket();lanServer.setReuseAddress(true);lanServer.bind(new InetSocketAddress(47777));lanStatus="Sala: "+getLanIp()+":47777 · esperando jugador";lanRunning=true;Socket peer=lanServer.accept();lanSocket=peer;lanStatus="Jugador conectado";lanExchange(peer,true);}catch(Exception e){lanStatus="Error LAN: "+e.getMessage();lanRunning=false;}},"SlugTerra-LAN-Host");lanThread.setDaemon(true);lanThread.start();
    }
    private void joinLan(){
        Gdx.input.getTextInput(new com.badlogic.gdx.Input.TextInputListener(){public void input(String ip){stopLan();lanStatus="Conectando...";lanThread=new Thread(()->{try{Socket peer=new Socket();peer.connect(new InetSocketAddress(ip.trim(),47777),5000);lanSocket=peer;lanRunning=true;lanStatus="Conectado a "+ip.trim();lanExchange(peer,false);}catch(Exception e){lanRunning=false;lanStatus="No se pudo conectar: "+e.getMessage();}},"SlugTerra-LAN-Client");lanThread.setDaemon(true);lanThread.start();}public void canceled(){}},"IP del anfitrión","192.168.1.100","IP del teléfono que creó la partida");
    }
    private void lanExchange(Socket peer,boolean host){
        try(BufferedReader in=new BufferedReader(new InputStreamReader(peer.getInputStream()));PrintWriter out=new PrintWriter(peer.getOutputStream(),true)){
            while(!peer.isClosed()&&!Thread.currentThread().isInterrupted()){
                String line;
                if(host){line=in.readLine();if(line==null)break;parseRemote(line);out.println(px+","+pz);}
                else {out.println(px+","+pz);line=in.readLine();if(line==null)break;parseRemote(line);}
            }
        }catch(Exception e){lanStatus="Conexión LAN cerrada";}finally{lanRunning=false;try{peer.close();}catch(Exception ignored){}}
    }
    private String getLanIp(){try{Enumeration<NetworkInterface> nets=NetworkInterface.getNetworkInterfaces();while(nets.hasMoreElements()){NetworkInterface n=nets.nextElement();if(!n.isUp()||n.isLoopback())continue;Enumeration<java.net.InetAddress> addrs=n.getInetAddresses();while(addrs.hasMoreElements()){java.net.InetAddress a=addrs.nextElement();if(a instanceof Inet4Address&&!a.isLoopbackAddress())return a.getHostAddress();}}}catch(Exception ignored){}return "IP no disponible";}
    private void parseRemote(String line){try{String[] v=line.split(",");if(v.length>=2){remoteX=MathUtils.clamp(Float.parseFloat(v[0]),-47,47);remoteZ=MathUtils.clamp(Float.parseFloat(v[1]),-47,47);}}catch(Exception ignored){}}
    private void stopLan(){lanRunning=false;try{if(lanSocket!=null)lanSocket.close();}catch(Exception ignored){}try{if(lanServer!=null)lanServer.close();}catch(Exception ignored){}if(lanThread!=null)lanThread.interrupt();lanSocket=null;lanServer=null;}
    @Override public void dispose(){stopLan();models.dispose();batch.dispose();shapes.dispose();font.dispose();for(Model m:owned)m.dispose();}
}
