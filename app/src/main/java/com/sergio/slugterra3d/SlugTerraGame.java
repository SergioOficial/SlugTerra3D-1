package com.sergio.slugterra3d;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.g3d.*;
import com.badlogic.gdx.math.collision.BoundingBox;
import net.mgsx.gltf.loaders.glb.GLBLoader;
import net.mgsx.gltf.scene3d.scene.SceneAsset;
import net.mgsx.gltf.scene3d.utils.MaterialConverter;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.TextureAttribute;
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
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
    private BlasterArsenal blasters;
    private ModelBuilder builder;
    private Environment environment;
    private PerspectiveCamera camera;
    private final Array<Model> owned = new Array<>();
    private final Array<Texture> ownedTextures = new Array<>();
    private Texture surfaceTexture, barkTexture;
    private final java.util.Map<String,Texture> customTextures = new java.util.HashMap<>();
    private final Array<ModelInstance> world = new Array<>();
    // Los SceneAsset conservan mallas y texturas; sus instancias se dibujan con el ModelBatch existente.
    private final Array<SceneAsset> importedAssets = new Array<>();
    private final Array<ModelInstance> importedWorld = new Array<>();
    private final Array<Slug> slugs = new Array<>();
    private final Array<Projectile> projectiles = new Array<>();
    private SpriteBatch batch;
    private ShapeRenderer shapes;
    private BitmapFont font;
    private FreeTypeFontGenerator fontGenerator;

    private float yaw = 0, pitch = 0, health = 100;
    private float px = 0, pz = 7, speed = 5.2f;
    private float moveX, moveY, moveOriginX, moveOriginY, lookX, lookY, walkTime = 0, jumpTime = 0, fireCooldown = 0;
    private float playerYaw = 0, gaitSide = 0;
    private int movePointer = -1, lookPointer = -1;
    private static final float JOYSTICK_RADIUS = 72f;
    private boolean moving, walking, looking, menu = true, inventory = false, running = false, paused = false, levelComplete = false;
    private int storyLevel = 1, unlockedLevel = 1, pausePage = 0;
    private int screen = 0; // 0 menu, 1 heroes, 2 armory, 3 collection, 4 credits, 5 LAN, 6 historia
    private int selectedHero = 0, selectedWeapon = 0, selectedSlug = 0;
    private int fire = 8, water = 5, energy = 3, captured = 0, quest = 0;
    private final String[] heroNames = {"ELI SHANE", "TRIXIE STING", "KORD ZANE", "PRONTO", "JUNJIE"};
    private final String[] weaponNames = {"BLÁSTER CLÁSICO · NARANJA/AZUL", "BLÁSTER RÁPIDO · TURQUESA/VIOLETA", "BLÁSTER PESADO · NEGRO/ROJO"};
    private final String[] slugNames = {"BURPY · INFURNUS", "FROSTCRAWLER · HIELO", "JOULES · TAZERLING", "HOVERBUG · AIRE", "BOON DOC · CURACIÓN", "ARACHNET · TELARAÑA", "NEGASHADE · SOMBRA", "ENIGMO · ILUSIÓN", "FLARINGO · FUEGO"};
    private final Color[] heroColors = {
        new Color(0.88f,0.30f,0.13f,1), new Color(0.72f,0.25f,0.65f,1),
        new Color(0.20f,0.53f,0.34f,1), new Color(0.86f,0.66f,0.19f,1),
        new Color(0.72f,0.20f,0.22f,1)
    };
    private final Color[] slugColors = {
        new Color(1f,0.25f,0.10f,1), new Color(0.16f,0.72f,1f,1),
        new Color(0.70f,0.30f,1f,1), new Color(.25f,.85f,.45f,1), new Color(.95f,.78f,.18f,1), new Color(.18f,.48f,.28f,1), new Color(.10f,.10f,.18f,1), new Color(.22f,.82f,.72f,1), new Color(1f,.42f,.12f,1)
    };

    private Model torsoModel, headModel, hairModel, armModel, legModel, bootModel, beltModel;
    private Model[] heroTorsoModels, heroArmModels, heroHairModels, heroBadgeModels;
    private Model heroEyeModel, heroPupilModel, slugMouthModel, slugCheekModel;
    private Model[] slugAntennaModels;
    private Model[] slugBodyModels, slugHeadModels, slugEyeModels, slugPupilModels, slugTailModels, projectileModels;
    private Model remoteModel;
    private CharacterRig heroRig;
    private long saveTime = 0;

    private volatile boolean lanRunning = false;
    private volatile String lanStatus = "Desconectado";
    private volatile float remoteX = 0, remoteZ = 0, remoteYaw = 0;
    private volatile int remoteHero = 0;
    private Thread lanThread;
    private ServerSocket lanServer;
    private Socket lanSocket;

    private static class CharacterRig {
        ModelInstance torso, head, hair, leftArm, rightArm, leftLeg, rightLeg, leftBoot, rightBoot, belt;
        ModelInstance eyeL, eyeR, pupilL, pupilR, badge;
    }
    private static class Slug {
        Vector3 p;
        int kind;
        boolean alive = true;
        float phase;
        ModelInstance body, head, eyeL, eyeR, pupilL, pupilR, tail, antennaL, antennaR, mouth, cheekL, cheekR;
        Slug(float x,float z,int k) { p=new Vector3(x,.35f,z);kind=k;phase=MathUtils.random(0,6.28f); }
    }
    private static class Projectile {
        Vector3 p, velocity;
        float life = 0, phase = 0;
        ModelInstance model;
        int kind;
        Projectile(float x,float y,float z,Vector3 v,int k,Model m) {
            p=new Vector3(x,y,z);velocity=v.cpy();kind=k;model=new ModelInstance(m);
        }
    }

    @Override public void create() {
        Gdx.graphics.setVSync(true);
        models = new ModelBatch();
        builder = new ModelBuilder();
        batch = new SpriteBatch();
        shapes = new ShapeRenderer();
        try {
            fontGenerator=new FreeTypeFontGenerator(Gdx.files.absolute("/system/fonts/Roboto-Regular.ttf"));
            FreeTypeFontGenerator.FreeTypeFontParameter fp=new FreeTypeFontGenerator.FreeTypeFontParameter();
            fp.size=34;fp.minFilter=Texture.TextureFilter.Linear;fp.magFilter=Texture.TextureFilter.Linear;
            font=fontGenerator.generateFont(fp);
        } catch(Throwable fontError) {
            font=new BitmapFont();
            font.getRegion().getTexture().setFilter(Texture.TextureFilter.Linear,Texture.TextureFilter.Linear);
        }
        font.setUseIntegerPositions(false);
        font.getData().setScale(1.0f);
        surfaceTexture = makePatternTexture(new Color(.42f,.48f,.40f,1),new Color(.72f,.76f,.63f,1),731);
        barkTexture = makePatternTexture(new Color(.25f,.13f,.075f,1),new Color(.48f,.29f,.14f,1),912);
        loadTexturePack();

        environment = new Environment();
        environment.set(new ColorAttribute(ColorAttribute.AmbientLight,.67f,.70f,.73f,1));
        environment.add(new DirectionalLight().set(.9f,.86f,.78f,-.45f,-.8f,-.35f));

        camera = new PerspectiveCamera(68,Gdx.graphics.getWidth(),Gdx.graphics.getHeight());
        camera.near=.1f;
        camera.far=180;

        buildAssets();
        blasters = new BlasterArsenal();
        blasters.create();
        buildWorld();
        loadExternalModels();
        load();
        buildHeroRig();

        Gdx.input.setInputProcessor(new InputAdapter() {
            @Override public boolean touchDown(int x,int y,int pointer,int button) {
                float sy=Gdx.graphics.getHeight()-y;
                float w=Gdx.graphics.getWidth(), h=Gdx.graphics.getHeight();
                float nx=x/w, ny=sy/h;

                if(menu) {
                    if(screen==0) {
                        if(ny>.575f) { screen=6; }
                        else if(ny>.455f) screen=1;
                        else if(ny>.355f) screen=2;
                        else if(ny>.255f) screen=3;
                        else if(ny>.155f) screen=5;
                        else screen=4;
                    } else if(screen==1) {
                        if(ny<.17f) { buildHeroRig(); save(); screen=0; }
                        else if(ny>.30f) {
                            int choice=MathUtils.clamp((int)(nx*5f),0,4);
                            selectedHero=choice;
                            buildHeroRig();
                            save();
                        } else screen=0;
                    } else if(screen==2) {
                        if(ny<.17f) screen=0;
                        else if(ny>.55f) selectedWeapon=0;
                        else if(ny>.37f) selectedWeapon=1;
                        else selectedWeapon=2;
                        save();
                    } else if(screen==3) {
                        if(ny<.17f) screen=0;
                        else selectedSlug=MathUtils.clamp((int)((.60f-ny)/.043f),0,slugNames.length-1);
                        save();
                    } else if(screen==4) {
                        if(ny<.25f) screen=0;
                    } else if(screen==5) {
                        if(ny>.50f) startLanHost();
                        else if(ny>.27f) joinLan();
                        else screen=0;
                    } else if(screen==6) {
                        if(ny<.035f) screen=0;
                        else {
                            int col=nx<.5f?0:1;
                            int row=MathUtils.clamp((int)((.52f-ny)/.105f),0,4);
                            int chosen=row*2+col+1;
                            if(chosen<=unlockedLevel) { storyLevel=chosen;quest=0;levelComplete=false;menu=false;paused=false;inventory=false;health=100;px=0;pz=7;yaw=0;pitch=0;save(); }
                        }
                    }
                    return true;
                }

                if(levelComplete) { menu=true;screen=6;levelComplete=false;return true; }
                if(paused) {
                    if(pausePage==0) {
                        if(ny<.36f) { paused=false; }
                        else if(ny<.53f) pausePage=1;
                        else { paused=false;menu=true;screen=0;pausePage=0;save(); }
                    } else { pausePage=0; }
                    return true;
                }
                if(nx>.88f && ny>.84f) { paused=true;pausePage=0;return true; }
                if(inventory) { if(ny<.30f || nx>.82f) inventory=false; return true; }
                if(nx<.30f && ny<.55f) { moving=true;movePointer=pointer;moveOriginX=moveX=x;moveOriginY=moveY=sy;return true; }
                if(nx>.70f && ny<.34f) { shootSlug();return true; }
                if(nx>.72f && ny<.50f) { captureSlug();return true; }
                if(nx>.72f && ny<.68f) { jumpTime=.55f;return true; }
                if(nx<.18f && ny>.78f) { inventory=true;return true; }
                if(nx>=.30f && ny<.94f) { looking=true;lookPointer=pointer;lookX=x;lookY=sy;return true; }
                return true;
            }
            @Override public boolean touchDragged(int x,int y,int pointer) {
                float sy=Gdx.graphics.getHeight()-y;
                if(moving && pointer==movePointer) { moveX=x;moveY=sy; }
                if(looking && pointer==lookPointer) {
                    yaw+=(x-lookX)*.24f;
                    pitch=MathUtils.clamp(pitch+(sy-lookY)*.16f,-28,32);
                    lookX=x;lookY=sy;
                }
                return true;
            }
            @Override public boolean touchUp(int x,int y,int pointer,int button) {
                if(pointer==movePointer) { moving=false;movePointer=-1; }
                if(pointer==lookPointer) { looking=false;lookPointer=-1; }
                return true;
            }
            @Override public boolean keyDown(int key) {
                if(key==Input.Keys.ESCAPE || key==Input.Keys.BACK) {
                    if(menu) { if(screen!=0)screen=0;else menu=false; }
                    else { paused=!paused;pausePage=0; }
                    return true;
                }
                if(key==Input.Keys.SPACE) { jumpTime=.55f;return true; }
                if(key==Input.Keys.E) { captureSlug();return true; }
                if(key==Input.Keys.F) { shootSlug();return true; }
                if(key==Input.Keys.I) { inventory=!inventory;return true; }
                if(key==Input.Keys.SHIFT_LEFT) { running=true;return true; }
                return false;
            }
            @Override public boolean keyUp(int key) {
                if(key==Input.Keys.SHIFT_LEFT) running=false;
                return false;
            }
        });
    }

    private Texture makePatternTexture(Color base,Color detail,int seed) {
        Pixmap pixmap=new Pixmap(128,128,Pixmap.Format.RGBA8888);
        pixmap.setColor(base);pixmap.fill();
        java.util.Random random=new java.util.Random(seed);
        for(int i=0;i<1800;i++) {
            float shade=.18f+random.nextFloat()*.42f;
            pixmap.setColor(detail.r,detail.g,detail.b,shade);
            int x=random.nextInt(128),y=random.nextInt(128);
            pixmap.drawPixel(x,y);
            if(i%9==0)pixmap.drawLine(x,y,Math.min(127,x+random.nextInt(4)),Math.min(127,y+random.nextInt(4)));
        }
        Texture texture=new Texture(pixmap);pixmap.dispose();
        texture.setWrap(Texture.TextureWrap.Repeat,Texture.TextureWrap.Repeat);
        texture.setFilter(Texture.TextureFilter.Linear,Texture.TextureFilter.Linear);
        ownedTextures.add(texture);return texture;
    }
    private void loadTexturePack() {
        try {
            com.badlogic.gdx.files.FileHandle manifest=Gdx.files.internal("textures/texture-pack.json");
            if(!manifest.exists()) return;
            JsonValue root=new JsonReader().parse(manifest);
            JsonValue entries=root.get("textures");
            if(entries==null) return;
            for(JsonValue entry=entries.child;entry!=null;entry=entry.next) {
                String key=entry.name;
                String relative=entry.asString();
                com.badlogic.gdx.files.FileHandle image=Gdx.files.internal("textures/"+relative);
                if(!image.exists()) {
                    Gdx.app.log("SlugTerra textures","Pendiente: "+image.path());
                    continue;
                }
                Texture texture=new Texture(image);
                texture.setFilter(Texture.TextureFilter.Linear,Texture.TextureFilter.Linear);
                texture.setWrap(Texture.TextureWrap.Repeat,Texture.TextureWrap.Repeat);
                customTextures.put(key,texture);
                ownedTextures.add(texture);
                Gdx.app.log("SlugTerra textures","Cargada "+key+" <- "+relative);
            }
        } catch(Throwable error) {
            Gdx.app.error("SlugTerra textures","No se pudo leer texture-pack.json; se usarán materiales integrados",error);
        }
    }
    private Material material(Color c,boolean glow,boolean bark) {
        return material(c,glow,bark,null);
    }
    private Material material(Color c,boolean glow,boolean bark,String textureKey) {
        Texture texture=textureKey==null?null:customTextures.get(textureKey);
        if(texture==null) texture=bark?barkTexture:surfaceTexture;
        Material m=texture==null?new Material():new Material(TextureAttribute.createDiffuse(texture));
        m.set(ColorAttribute.createDiffuse(textureKey!=null && texture!=null?Color.WHITE:c));
        if(glow)m.set(ColorAttribute.createEmissive(c.cpy().mul(.35f)));
        return m;
    }
    private Model makeBox(float w,float h,float d,Color c,boolean glow) { return makeBox(w,h,d,c,glow,null); }
    private Model makeBox(float w,float h,float d,Color c,boolean glow,String textureKey) {
        Material m=material(c,glow,false,textureKey);
        if(glow)m.set(ColorAttribute.createEmissive(c.cpy().mul(.35f)));
        Model model=builder.createBox(w,h,d,m,VertexAttributes.Usage.Position|VertexAttributes.Usage.Normal|VertexAttributes.Usage.TextureCoordinates);
        owned.add(model);return model;
    }
    private Model makeSphere(float w,float h,float d,Color c,boolean glow) { return makeSphere(w,h,d,c,glow,null); }
    private Model makeSphere(float w,float h,float d,Color c,boolean glow,String textureKey) {
        Material m=material(c,glow,false,textureKey);
        Model model=builder.createSphere(w,h,d,24,20,m,VertexAttributes.Usage.Position|VertexAttributes.Usage.Normal|VertexAttributes.Usage.TextureCoordinates);
        owned.add(model);return model;
    }
    private Model makeCylinder(float w,float h,float d,Color c) { return makeCylinder(w,h,d,c,null); }
    private Model makeCylinder(float w,float h,float d,Color c,String textureKey) {
        Model model=builder.createCylinder(w,h,d,24,material(c,false,true,textureKey),VertexAttributes.Usage.Position|VertexAttributes.Usage.Normal|VertexAttributes.Usage.TextureCoordinates);
        owned.add(model);return model;
    }
    private void addWorld(Model m,float x,float y,float z) {
        ModelInstance i=new ModelInstance(m);i.transform.setToTranslation(x,y,z);world.add(i);
    }
    private void buildAssets() {
        // Base humanoide estilo chibi: piezas cúbicas separadas y proporciones legibles.
        torsoModel=makeBox(.72f,.92f,.48f,Color.WHITE,false);
        headModel=makeBox(.90f,.90f,.76f,new Color(.88f,.66f,.49f,1),false,"hero_face");
        hairModel=makeBox(.88f,.34f,.76f,new Color(.20f,.10f,.06f,1),false);
        armModel=makeBox(.28f,.78f,.28f,Color.WHITE,false);
        legModel=makeBox(.32f,.78f,.32f,new Color(.14f,.17f,.22f,1),false);
        bootModel=makeBox(.42f,.24f,.52f,new Color(.10f,.12f,.16f,1),false);
        beltModel=makeBox(.86f,.16f,.52f,new Color(.10f,.10f,.12f,1),false);
        heroTorsoModels=new Model[5];heroArmModels=new Model[5];heroHairModels=new Model[5];heroBadgeModels=new Model[5];
        heroEyeModel=makeSphere(.14f,.16f,.08f,Color.WHITE,false);
        heroPupilModel=makeSphere(.065f,.085f,.045f,new Color(.025f,.035f,.05f,1),false);
        Color[] hairColors={new Color(.25f,.12f,.07f,1),new Color(.12f,.08f,.10f,1),new Color(.18f,.13f,.09f,1),new Color(.54f,.34f,.12f,1),new Color(.10f,.08f,.08f,1)};
        String[] heroIds={"eli","trixie","kord","pronto","junjie"};
        for(int i=0;i<5;i++) {
            String prefix="hero_"+heroIds[i]+"_";
            heroTorsoModels[i]=makeBox(.76f,.96f,.50f,heroColors[i],false,prefix+"body");
            heroArmModels[i]=makeBox(.30f,.80f,.30f,heroColors[i],false,prefix+"arms");
            heroHairModels[i]=makeBox(.88f,.34f,.76f,hairColors[i],false);
            heroBadgeModels[i]=makeSphere(.22f,.22f,.09f,i==0?new Color(.98f,.76f,.20f,1):heroColors[i].cpy().lerp(Color.WHITE,.35f),true);
        }

        slugBodyModels=new Model[slugNames.length];slugHeadModels=new Model[slugNames.length];slugEyeModels=new Model[slugNames.length];slugPupilModels=new Model[slugNames.length];slugTailModels=new Model[slugNames.length];slugAntennaModels=new Model[slugNames.length];
        slugMouthModel=makeSphere(.18f,.055f,.055f,new Color(.16f,.035f,.035f,1),false);
        slugCheekModel=makeSphere(.12f,.085f,.06f,new Color(1f,.48f,.48f,1),false);
        String[] slugIds={"burpy","frostcrawler","joules","hoverbug","boondoc","arachnet","negashade","enigmo","flaringo"};
        for(int i=0;i<slugNames.length;i++) {
            String prefix="slug_"+slugIds[i]+"_";
            slugBodyModels[i]=makeSphere(1.05f,.66f,.72f,slugColors[i],true,prefix+"body");
            slugHeadModels[i]=makeSphere(.68f,.60f,.66f,slugColors[i].cpy().lerp(Color.WHITE,.12f),true,prefix+"head");
            slugEyeModels[i]=makeSphere(.18f,.20f,.14f,Color.WHITE,false);
            slugPupilModels[i]=makeSphere(.08f,.10f,.07f,new Color(.04f,.05f,.08f,1),false);
            slugTailModels[i]=makeSphere(.72f,.24f,.32f,slugColors[i].cpy().mul(.78f),true,prefix+"tail");
            slugAntennaModels[i]=makeSphere(.16f,.42f,.16f,slugColors[i].cpy().lerp(Color.WHITE,.28f),true);
        }
        projectileModels=new Model[slugNames.length];
        for(int i=0;i<slugNames.length;i++)projectileModels[i]=makeSphere(.34f,.34f,.72f,slugColors[i],true);
        remoteModel=makeSphere(.75f,1.35f,.55f,new Color(.20f,.85f,1f,1),true);
    }

    private void buildWorld() {
        // Claro central con senderos, ruinas y vegetación para dar referencias visuales.
        addWorld(makeBox(120,1,120,new Color(.13f,.24f,.19f,1),false,"world_ground"),0,-.55f,0);
        addWorld(makeBox(120,1,120,new Color(.035f,.075f,.11f,1),false),0,35,0);

        Model trunk=makeCylinder(.58f,5.2f,.58f,new Color(.29f,.17f,.10f,1),"world_bark");
        Model[] crowns={
            makeSphere(3.2f,3.6f,3.1f,new Color(.08f,.31f,.22f,1),false,"world_leaves"),
            makeSphere(2.8f,3.1f,2.9f,new Color(.12f,.39f,.26f,1),false,"world_leaves"),
            makeSphere(2.4f,2.7f,2.5f,new Color(.15f,.34f,.25f,1),false,"world_leaves")
        };
        Model bushA=makeSphere(1.5f,.9f,1.3f,new Color(.08f,.30f,.18f,1),false,"world_leaves");
        Model bushB=makeSphere(1.1f,.7f,1.0f,new Color(.16f,.42f,.22f,1),false,"world_leaves");
        Model rockA=makeSphere(1.25f,.72f,1.05f,new Color(.30f,.34f,.34f,1),false);
        Model rockB=makeSphere(.82f,.48f,.76f,new Color(.40f,.39f,.34f,1),false);
        Model rockC=makeSphere(.55f,.34f,.62f,new Color(.23f,.29f,.31f,1),false);
        Model stem=makeCylinder(.20f,.65f,.20f,new Color(.78f,.72f,.55f,1));
        Model cap=makeSphere(.78f,.34f,.78f,new Color(.72f,.22f,.18f,1),false);
        Model crystal=makeSphere(.45f,1.25f,.45f,new Color(.10f,.75f,.88f,1),true,"world_crystal_blue");
        Model crystal2=makeSphere(.30f,.82f,.30f,new Color(.68f,.28f,1,1),true,"world_crystal_purple");

        // Árboles y matorrales en grupos, evitando el área inicial.
        for(int i=0;i<72;i++) {
            float x=MathUtils.random(-52,52),z=MathUtils.random(-52,52);
            if(x*x+z*z<155)continue;
            addWorld(trunk,x,2.2f,z);
            addWorld(crowns[i%3],x,5.6f,z);
            if(i%2==0)addWorld(bushA,x+MathUtils.random(-2,2),.35f,z+MathUtils.random(-2,2));
            if(i%3==0)addWorld(bushB,x+MathUtils.random(-2,2),.25f,z+MathUtils.random(-2,2));
        }

        // Rocas, hongos y cristales repartidos por el bosque.
        for(int i=0;i<95;i++) {
            float x=MathUtils.random(-50,50),z=MathUtils.random(-50,50);
            if(x*x+z*z<85)continue;
            Model rock=i%3==0?rockA:(i%3==1?rockB:rockC);
            addWorld(rock,x,rock==rockA?.02f:(rock==rockB?.02f:.02f),z);
            if(i%7==0) {
                addWorld(stem,x+1.1f,.32f,z+.4f);
                addWorld(cap,x+1.1f,.78f,z+.4f);
            }
            if(i%4==0)addWorld(i%8==0?crystal:crystal2,x+MathUtils.random(-1.4f,1.4f),.48f,z+MathUtils.random(-1.4f,1.4f));
        }

        // Camino de losas desde el punto de aparición hasta el portal.
        Model pathStone=makeBox(2.7f,.18f,2.2f,new Color(.30f,.37f,.36f,1),false);
        for(int i=0;i<24;i++) {
            float z=5f-i*2.35f;
            addWorld(pathStone,0,-.34f,z);
            if(i%2==0)addWorld(rockB,1.9f,-.20f,z-.5f);
        }

        // Portal antiguo como punto de referencia del mapa.
        Model pillar=makeBox(.85f,6.5f,.9f,new Color(.27f,.37f,.39f,1),false);
        Model lintel=makeBox(6.1f,.85f,.95f,new Color(.34f,.45f,.45f,1),false);
        Model portalGlow=makeBox(3.6f,4.6f,.18f,new Color(.08f,.58f,.82f,1),true);
        addWorld(pillar,-3.0f,3.0f,-48f);addWorld(pillar,3.0f,3.0f,-48f);
        addWorld(lintel,0,6.2f,-48f);addWorld(portalGlow,0,2.9f,-47.48f);
        Model crystalTall=makeSphere(.42f,1.8f,.42f,new Color(.10f,.75f,.88f,1),true);
        addWorld(crystalTall,-4.3f,.7f,-46.5f);addWorld(crystalTall,4.3f,.7f,-46.5f);

        // Agua decorativa y formaciones luminosas.
        addWorld(makeBox(9,.12f,30,new Color(.02f,.22f,.38f,1),true),27,-.22f,-10);
        for(int i=0;i<42;i++) {
            float x=MathUtils.random(-48,48),z=MathUtils.random(-48,48);
            addWorld(i%2==0?crystal:crystal2,x,.40f,z);
        }

        // Babosas repartidas, con algunas cerca del camino inicial.
        for(int i=0;i<45;i++) {
            int kind=i%slugNames.length;
            float x=i<9?MathUtils.random(-10,10):MathUtils.random(-38,38);
            float z=i<9?MathUtils.random(-12,4):MathUtils.random(-38,38);
            slugs.add(new Slug(x,z,kind));
        }
    }


    /**
     * Carga GLB reales con gdx-gltf y los incorpora al mismo ModelBatch del mundo.
     * El tamaño se normaliza usando el bounding box para que modelos de distintas
     * escalas puedan convivir en el escenario sin alterar el sistema de controles.
     */
    private ModelInstance loadExternalModel(String file, float x, float y, float z, float targetSize, float rotationY) {
        try {
            SceneAsset asset = new GLBLoader().load(Gdx.files.internal("models/" + file));
            if (asset == null || asset.scene == null || asset.scene.model == null) {
                if (asset != null) asset.dispose();
                Gdx.app.error("SlugTerra GLB", "El archivo no contiene una escena válida: " + file);
                return null;
            }
            importedAssets.add(asset);
            Model model = asset.scene.model;
            // El juego usa el shader estándar de LibGDX; convertimos los factores PBR
            // a materiales difusos compatibles para evitar shaders PBR obligatorios.
            MaterialConverter.makeCompatible(model.materials);
            ModelInstance instance = new ModelInstance(model);
            BoundingBox bounds = new BoundingBox();
            instance.calculateBoundingBox(bounds);
            Vector3 dimensions = new Vector3();
            Vector3 center = new Vector3();
            bounds.getDimensions(dimensions);
            bounds.getCenter(center);
            float largest = Math.max(dimensions.x, Math.max(dimensions.y, dimensions.z));
            float scale = largest > 0.0001f ? targetSize / largest : 1f;
            instance.transform.idt()
                .translate(x, y, z)
                .rotate(Vector3.Y, rotationY)
                .scale(scale, scale, scale)
                .translate(-center.x, -center.y, -center.z);
            importedWorld.add(instance);
            Gdx.app.log("SlugTerra GLB", "Modelo visible en escena: " + file + " · escala " + scale);
            return instance;
        } catch (Throwable error) {
            Gdx.app.error("SlugTerra GLB", "No se pudo cargar " + file + "; el juego continuará con los modelos integrados.", error);
            return null;
        }
    }

    private void loadExternalModels() {
        // Vegetación de malla real repartida por el bosque.
        ModelInstance bush = loadExternalModel("Bush001.glb", 0, 0, 0, 2.4f, 0);
        if (bush != null) {
            for (int i = 0; i < 28; i++) {
                float x = MathUtils.random(-48f, 48f);
                float z = MathUtils.random(-48f, 48f);
                if (x*x + z*z < 150f) continue;
                ModelInstance copy = new ModelInstance(bush);
                copy.transform.idt().translate(x, -.48f, z)
                    .rotate(Vector3.Y, MathUtils.random(0f, 360f))
                    .scale(1f, MathUtils.random(.75f, 1.2f), 1f);
                importedWorld.add(copy);
            }
        }
        ModelInstance grass = loadExternalModel("Grass001.glb", 0, 0, 0, .85f, 0);
        if (grass != null) {
            for (int i = 0; i < 48; i++) {
                float x = MathUtils.random(-50f, 50f);
                float z = MathUtils.random(-50f, 50f);
                if (x*x + z*z < 95f) continue;
                ModelInstance copy = new ModelInstance(grass);
                copy.transform.idt().translate(x, -.48f, z)
                    .rotate(Vector3.Y, MathUtils.random(0f, 360f))
                    .scale(MathUtils.random(.7f, 1.25f), MathUtils.random(.7f, 1.25f), MathUtils.random(.7f, 1.25f));
                importedWorld.add(copy);
            }
        }

        // Criaturas marinas reales como fauna decorativa cerca de la zona de agua.
        loadExternalModel("Jellyfish.glb", 27f, 2.2f, -10f, 2.1f, 25f);
        loadExternalModel("Anglerfish.glb", 32f, .25f, -15f, 2.4f, -35f);
    }

    private ModelInstance instance(Model m) { return new ModelInstance(m); }
    private void setPart(ModelInstance part,float x,float y,float z,float sx,float sy,float sz,float yawDeg,float rollDeg) {
        part.transform.idt().translate(x,y,z).rotate(Vector3.Y,yawDeg).rotate(Vector3.Z,rollDeg).scale(sx,sy,sz);
    }
    private void setLimb(ModelInstance part,float pivotX,float pivotY,float pivotZ,float sx,float sy,float sz,float yawDeg,float swingDeg) {
        part.transform.idt().translate(pivotX,pivotY,pivotZ).rotate(Vector3.Y,yawDeg).rotate(Vector3.X,swingDeg).translate(0,-.40f,0).scale(sx,sy,sz);
    }
    private void setHeroPart(ModelInstance part,float rootX,float y,float rootZ,float localX,float localZ,float sx,float sy,float sz,float yawDeg,float rollDeg) {
        float rad=yawDeg*MathUtils.degreesToRadians;
        float c=MathUtils.cos(rad), sn=MathUtils.sin(rad);
        float wx=rootX+localX*c+localZ*sn;
        float wz=rootZ-localX*sn+localZ*c;
        setPart(part,wx,y,wz,sx,sy,sz,yawDeg,rollDeg);
    }
    private void setHeroLimb(ModelInstance part,float rootX,float pivotY,float rootZ,float localX,float localZ,float sx,float sy,float sz,float yawDeg,float swingDeg) {
        float rad=yawDeg*MathUtils.degreesToRadians;
        float c=MathUtils.cos(rad), sn=MathUtils.sin(rad);
        float wx=rootX+localX*c+localZ*sn;
        float wz=rootZ-localX*sn+localZ*c;
        setLimb(part,wx,pivotY,wz,sx,sy,sz,yawDeg,swingDeg);
    }
    private void buildHeroRig() {
        heroRig=new CharacterRig();
        heroRig.torso=instance(heroTorsoModels[selectedHero]);heroRig.head=instance(headModel);heroRig.hair=instance(heroHairModels[selectedHero]);
        heroRig.leftArm=instance(heroArmModels[selectedHero]);heroRig.rightArm=instance(heroArmModels[selectedHero]);
        heroRig.leftLeg=instance(legModel);heroRig.rightLeg=instance(legModel);
        heroRig.leftBoot=instance(bootModel);heroRig.rightBoot=instance(bootModel);
        heroRig.belt=instance(beltModel);
        heroRig.eyeL=instance(heroEyeModel);heroRig.eyeR=instance(heroEyeModel);
        heroRig.pupilL=instance(heroPupilModel);heroRig.pupilR=instance(heroPupilModel);
        heroRig.badge=instance(heroBadgeModels[selectedHero]);
    }
    private void renderHero(float time) {
        float bob=walking?Math.abs(MathUtils.sin(time*9f))*.07f:0;
        float legSwing=walking?MathUtils.sin(time*9f)*(running?34f:25f):0;
        float armSwing=walking?MathUtils.sin(time*9f+MathUtils.PI)*(running?29f:21f):0;
        float rootX=px, rootZ=pz;
        float bodyY=.96f+bob+(jumpTime>0?MathUtils.sin((.55f-jumpTime)/.55f*MathUtils.PI)*1.0f:0);
        float yawDeg=playerYaw;
        setHeroPart(heroRig.torso,rootX,bodyY,rootZ,0,0,.86f,.94f,.78f,yawDeg,walking?MathUtils.clamp(gaitSide,-1f,1f)*-4f:0);
        setHeroPart(heroRig.head,rootX,bodyY+1.02f,rootZ,0,0,.72f,.76f,.72f,yawDeg,walking?-armSwing*.08f:0);
        float hairW=selectedHero==1?.58f:(selectedHero==3?.48f:.51f);
        float hairH=selectedHero==4?.18f:.25f;
        setHeroPart(heroRig.hair,rootX,bodyY+1.27f,rootZ,0,-.02f,hairW,hairH,.58f,yawDeg,0);
        setHeroPart(heroRig.eyeL,rootX,bodyY+1.04f,rootZ,-.12f,-.225f,.78f,.78f,.78f,yawDeg,0);
        setHeroPart(heroRig.eyeR,rootX,bodyY+1.04f,rootZ,.12f,-.225f,.78f,.78f,.78f,yawDeg,0);
        setHeroPart(heroRig.pupilL,rootX,bodyY+1.04f,rootZ,-.12f,-.27f,.82f,.82f,.82f,yawDeg,0);
        setHeroPart(heroRig.pupilR,rootX,bodyY+1.04f,rootZ,.12f,-.27f,.82f,.82f,.82f,yawDeg,0);
        setHeroPart(heroRig.badge,rootX,bodyY+.14f,rootZ,0,-.32f,.90f,.90f,.90f,yawDeg,0);
        setHeroLimb(heroRig.leftArm,rootX,bodyY+.55f,rootZ,-.36f,0,.42f,.82f,.42f,yawDeg,armSwing);
        setHeroLimb(heroRig.rightArm,rootX,bodyY+.55f,rootZ,.36f,0,.42f,.82f,.42f,yawDeg,-armSwing-8);
        setHeroLimb(heroRig.leftLeg,rootX,bodyY-.42f,rootZ,-.18f,0,.45f,.90f,.48f,yawDeg,legSwing);
        setHeroLimb(heroRig.rightLeg,rootX,bodyY-.42f,rootZ,.18f,0,.45f,.90f,.48f,yawDeg,-legSwing);
        setHeroPart(heroRig.leftBoot,rootX,bodyY-1.23f,rootZ,-.18f,-.12f,.38f,.22f,.55f,yawDeg,legSwing*.55f);
        setHeroPart(heroRig.rightBoot,rootX,bodyY-1.23f,rootZ,.18f,-.12f,.38f,.22f,.55f,yawDeg,-legSwing*.55f);
        setHeroPart(heroRig.belt,rootX,bodyY-.34f,rootZ,0,0,.82f,.13f,.72f,yawDeg,0);
        models.render(heroRig.torso,environment);
        models.render(heroRig.head,environment);models.render(heroRig.hair,environment);
        models.render(heroRig.eyeL,environment);models.render(heroRig.eyeR,environment);
        models.render(heroRig.pupilL,environment);models.render(heroRig.pupilR,environment);models.render(heroRig.badge,environment);
        models.render(heroRig.leftArm,environment);
        models.render(heroRig.rightArm,environment);
        models.render(heroRig.leftLeg,environment);models.render(heroRig.rightLeg,environment);
        models.render(heroRig.leftBoot,environment);models.render(heroRig.rightBoot,environment);models.render(heroRig.belt,environment);
    }

    private void setSlugPart(ModelInstance part,float x,float y,float z,float sx,float sy,float sz,float yawDeg) {
        part.transform.idt().translate(x,y,z).rotate(Vector3.Y,yawDeg).scale(sx,sy,sz);
    }
    private void createSlugParts(Slug s) {
        int k=s.kind;
        s.body=instance(slugBodyModels[k]);s.head=instance(slugHeadModels[k]);
        s.eyeL=instance(slugEyeModels[k]);s.eyeR=instance(slugEyeModels[k]);
        s.pupilL=instance(slugPupilModels[k]);s.pupilR=instance(slugPupilModels[k]);
        s.tail=instance(slugTailModels[k]);
        s.antennaL=instance(slugAntennaModels[k]);s.antennaR=instance(slugAntennaModels[k]);
        s.mouth=instance(slugMouthModel);s.cheekL=instance(slugCheekModel);s.cheekR=instance(slugCheekModel);
    }
    private void renderSlug(Slug s,float dt) {
        if(!s.alive)return;
        if(s.body==null)createSlugParts(s);
        s.phase+=dt*3.8f;
        float bounce=MathUtils.sin(s.phase)*.10f;
        float yawDeg=MathUtils.sin(s.phase*.45f)*12f;
        float y=s.p.y+bounce;
        setSlugPart(s.body,s.p.x,y,s.p.z,1.0f,.78f,1.12f,yawDeg);
        setSlugPart(s.head,s.p.x,y+.04f,s.p.z-.55f,.66f,.72f,.72f,yawDeg);
        setSlugPart(s.eyeL,s.p.x-.22f,y+.27f,s.p.z-.93f,.9f,.9f,.9f,yawDeg);
        setSlugPart(s.eyeR,s.p.x+.22f,y+.27f,s.p.z-.93f,.9f,.9f,.9f,yawDeg);
        setSlugPart(s.pupilL,s.p.x-.22f,y+.27f,s.p.z-1.055f,1,1,1,yawDeg);
        setSlugPart(s.pupilR,s.p.x+.22f,y+.27f,s.p.z-1.055f,1,1,1,yawDeg);
        setSlugPart(s.tail,s.p.x,y-.10f,s.p.z+.78f,.85f,.8f,1.1f,yawDeg);
        float feeler=.55f+(s.kind%3)*.12f;
        setSlugPart(s.antennaL,s.p.x-.25f,y+.48f,s.p.z-.62f,.75f,feeler,.75f,yawDeg-10);
        setSlugPart(s.antennaR,s.p.x+.25f,y+.48f,s.p.z-.62f,.75f,feeler,.75f,yawDeg+10);
        setSlugPart(s.mouth,s.p.x,y-.13f,s.p.z-1.02f,1,1,1,yawDeg);
        setSlugPart(s.cheekL,s.p.x-.38f,y+.03f,s.p.z-.91f,1,1,1,yawDeg);
        setSlugPart(s.cheekR,s.p.x+.38f,y+.03f,s.p.z-.91f,1,1,1,yawDeg);
        models.render(s.body,environment);models.render(s.head,environment);
        models.render(s.eyeL,environment);models.render(s.eyeR,environment);
        models.render(s.pupilL,environment);models.render(s.pupilR,environment);models.render(s.tail,environment);
        models.render(s.antennaL,environment);models.render(s.antennaR,environment);
        models.render(s.mouth,environment);models.render(s.cheekL,environment);models.render(s.cheekR,environment);
    }

    private void load() {
        Preferences p=Gdx.app.getPreferences("slugterra-profile");
        fire=p.getInteger("fire",8);water=p.getInteger("water",5);energy=p.getInteger("energy",3);
        captured=p.getInteger("captured",0);quest=p.getInteger("quest",0);
        selectedHero=MathUtils.clamp(p.getInteger("hero",0),0,4);
        selectedWeapon=MathUtils.clamp(p.getInteger("weapon",0),0,2);
        selectedSlug=MathUtils.clamp(p.getInteger("slug",0),0,slugNames.length-1);
        unlockedLevel=MathUtils.clamp(p.getInteger("unlockedLevel",1),1,10);
        px=p.getFloat("playerX",0);pz=p.getFloat("playerZ",7);
    }
    private void save() {
        Preferences p=Gdx.app.getPreferences("slugterra-profile");
        p.putInteger("fire",fire);p.putInteger("water",water);p.putInteger("energy",energy);
        p.putInteger("captured",captured);p.putInteger("quest",quest);p.putInteger("unlockedLevel",unlockedLevel);
        p.putInteger("hero",selectedHero);p.putInteger("weapon",selectedWeapon);p.putInteger("slug",selectedSlug);
        p.putFloat("playerX",px);p.putFloat("playerZ",pz);p.flush();
    }

    private int ammoFor(int kind) { int type=kind%3;return type==0?fire:(type==1?water:energy); }
    private void useAmmo(int kind) { int type=kind%3;if(type==0)fire--;else if(type==1)water--;else energy--; }
    private void checkLevelGoal() {
        if(!levelComplete && storyLevel>0 && quest>=5) {
            levelComplete=true;
            unlockedLevel=Math.max(unlockedLevel,Math.min(10,storyLevel+1));
            save();
        }
    }
    private void shootSlug() {
        if(fireCooldown>0)return;
        int kind=selectedSlug;
        if(ammoFor(kind)<=0) {
            if(fire>0)kind=0;else if(water>0)kind=1;else if(energy>0)kind=2;else return;
        }
        useAmmo(kind);
        float rad=yaw*MathUtils.degreesToRadians;
        float pitchRad=pitch*MathUtils.degreesToRadians;
        Vector3 dir=new Vector3(-MathUtils.sin(rad)*MathUtils.cos(pitchRad),MathUtils.sin(pitchRad),-MathUtils.cos(rad)*MathUtils.cos(pitchRad)).nor();
        Vector3 right=dir.cpy().crs(Vector3.Y).nor();
        Vector3 start=camera.position.cpy().mulAdd(dir,.85f).mulAdd(right,.20f);
        Projectile p=new Projectile(start.x,start.y,start.z,dir.scl(19f),kind,projectileModels[kind]);
        projectiles.add(p);
        fireCooldown=selectedWeapon==1?.22f:(selectedWeapon==2?.62f:.42f);
        save();
    }
    private void captureSlug() {
        Slug nearest=null;float best=4.5f;
        for(Slug s:slugs)if(s.alive) {
            float d=Vector3.dst(px,0,pz,s.p.x,0,s.p.z);
            if(d<best){best=d;nearest=s;}
        }
        if(nearest!=null) {
            nearest.alive=false;captured++;
            if(nearest.kind%3==0)fire+=2;else if(nearest.kind%3==1)water+=2;else energy+=2;
            quest=Math.min(5,quest+1);checkLevelGoal();save();
        }
    }
    private void update(float dt) {
        fireCooldown=Math.max(0,fireCooldown-dt);
        if(menu || paused || levelComplete)return;
        float forward=0,side=0;
        if(moving) {
            float dx=moveX-moveOriginX;
            float dy=moveY-moveOriginY;
            float distance=(float)Math.sqrt(dx*dx+dy*dy);
            float scale=distance>JOYSTICK_RADIUS?JOYSTICK_RADIUS/distance:1f;
            side=MathUtils.clamp(dx*scale/JOYSTICK_RADIUS,-1,1);
            forward=MathUtils.clamp(dy*scale/JOYSTICK_RADIUS,-1,1);
        }
        if(Gdx.input.isKeyPressed(Input.Keys.W))forward=1;
        if(Gdx.input.isKeyPressed(Input.Keys.S))forward=-1;
        if(Gdx.input.isKeyPressed(Input.Keys.A))side=-1;
        if(Gdx.input.isKeyPressed(Input.Keys.D))side=1;
        if(Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT))running=true;
        else if(!Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT))running=false;
        float rad=yaw*MathUtils.degreesToRadians;
        float velocity=running?8.0f:speed;
        float dx=(-MathUtils.sin(rad)*forward+MathUtils.cos(rad)*side);
        float dz=(-MathUtils.cos(rad)*forward-MathUtils.sin(rad)*side);
        float movementInput=Math.abs(forward)+Math.abs(side);
        walking=movementInput>.05f;
        gaitSide=walking?side:0;
        if(walking) {
            float desiredYaw=MathUtils.atan2(-dx,-dz)*MathUtils.radiansToDegrees;
            playerYaw=MathUtils.lerpAngleDeg(playerYaw,desiredYaw,Math.min(1f,dt*11f));
            walkTime+=dt*(running?1.45f:1f);
        }
        px+=dx*velocity*dt;pz+=dz*velocity*dt;
        px=MathUtils.clamp(px,-55,55);pz=MathUtils.clamp(pz,-55,55);
        if(jumpTime>0)jumpTime=Math.max(0,jumpTime-dt);

        float pitchRad=pitch*MathUtils.degreesToRadians;
        Vector3 eye=new Vector3(px,1.62f+(jumpTime>0?.45f:0),pz);
        Vector3 firstPersonDirection=new Vector3(-MathUtils.sin(rad)*MathUtils.cos(pitchRad),MathUtils.sin(pitchRad),-MathUtils.cos(rad)*MathUtils.cos(pitchRad)).nor();
        camera.position.set(eye);
        camera.direction.set(firstPersonDirection);
        camera.up.set(Vector3.Y);camera.update();

        for(Projectile p:projectiles) {
            p.life+=dt;p.phase+=dt*14f;p.p.mulAdd(p.velocity,dt);
            // Impacto de babosa: el proyectil la envuelve y la convierte en munición capturada.
            if(p.life>.28f) {
                for(Slug slugTarget:slugs) if(slugTarget.alive && Vector3.dst(p.p.x,p.p.y,p.p.z,slugTarget.p.x,slugTarget.p.y,slugTarget.p.z)<1.05f) {
                    slugTarget.alive=false;captured++;
                    if(slugTarget.kind%3==0)fire+=2;else if(slugTarget.kind%3==1)water+=2;else energy+=2;
                    quest=Math.min(5,quest+1);checkLevelGoal();save();p.life=3f;break;
                }
            }
        }
        for(int i=projectiles.size-1;i>=0;i--) {
            Projectile p=projectiles.get(i);
            if(p.life>2.4f || Math.abs(p.p.x)>65 || Math.abs(p.p.z)>65)projectiles.removeIndex(i);
        }
    }

    @Override public void render() {
        float dt=Math.min(Gdx.graphics.getDeltaTime(),.04f);
        update(dt);
        ScreenUtils.clear(.018f,.045f,.075f,1,true);
        if(!menu) {
            models.begin(camera);
            for(ModelInstance i:world)models.render(i,environment);
            for(ModelInstance i:importedWorld)models.render(i,environment);
            for(Slug s:slugs)renderSlug(s,dt);
            for(Projectile p:projectiles) {
                float morph=MathUtils.clamp(p.life/.28f,.08f,1f);
                float pulse=morph*(1f+MathUtils.sin(p.phase)*.14f);
                p.model.transform.idt().translate(p.p).rotate(Vector3.Y,yaw+p.phase*18f).rotate(Vector3.X,p.phase*9f).scale(pulse,pulse,pulse*(1.15f+MathUtils.sin(p.phase)*.18f));
                models.render(p.model,environment);
            }
            if(lanRunning) {
                ModelInstance other=new ModelInstance(remoteModel);
                other.transform.setToTranslation(remoteX,.9f,remoteZ).rotate(Vector3.Y,remoteYaw);
                models.render(other,environment);
            }
            blasters.render(models,environment,camera,selectedWeapon);
            models.end();
        }
        drawHud();
    }

    private void drawText(String value,float x,float y,float scale,Color color) {
        font.getData().setScale(scale*(fontGenerator!=null?.5f:1f));font.setColor(color);font.draw(batch,value,x,y);
    }
    private void drawHud() {
        float w=Gdx.graphics.getWidth(),h=Gdx.graphics.getHeight();
        batch.begin();
        if(menu) {
            drawText("SLUGTERRA 3D",w*.37f,h*.87f,2.8f,new Color(.56f,1f,.82f,1));
            if(screen==0) {
                drawText("EXPLORA · CAPTURA · COMBATE",w*.36f,h*.77f,1.0f,new Color(.66f,.88f,1f,1));
                drawText("▶  MODO HISTORIA",w*.41f,h*.62f,1.35f,Color.WHITE);
                drawText("PERSONAJES",w*.43f,h*.49f,1.15f,Color.WHITE);
                drawText("ARSENAL",w*.45f,h*.39f,1.15f,Color.WHITE);
                drawText("COLECCIÓN",w*.43f,h*.29f,1.15f,Color.WHITE);
                drawText("MULTIJUGADOR LAN",w*.40f,h*.19f,1.0f,Color.WHITE);
                drawText("CRÉDITOS",w*.45f,h*.09f,.95f,Color.WHITE);
            } else if(screen==1) {
                drawText("SELECCIONA TU EXPLORADOR",w*.34f,h*.68f,1.5f,Color.WHITE);
                for(int i=0;i<5;i++) {
                    Color c=i==selectedHero?Color.GREEN:Color.WHITE;
                    drawText(heroNames[i],w*(.08f+i*.185f),h*.43f,.82f,c);
                    drawText(i==selectedHero?"ELEGIDO":"SELECCIONAR",w*(.08f+i*.185f),h*.34f,.58f,c);
                }
                drawText("VOLVER",w*.46f,h*.12f,1.15f,Color.WHITE);
            } else if(screen==2) {
                drawText("ARSENAL · LANZADORES",w*.36f,h*.68f,1.5f,Color.WHITE);
                for(int i=0;i<3;i++)drawText((i==selectedWeapon?"▶ ":"")+weaponNames[i],w*.37f,h*(.55f-i*.16f),1.1f,i==selectedWeapon?Color.GREEN:Color.WHITE);
                drawText("VOLVER",w*.46f,h*.12f,1.15f,Color.WHITE);
            } else if(screen==3) {
                drawText("ALMACÉN DE BABOSAS",w*.37f,h*.68f,1.5f,Color.WHITE);
                drawText("FUEGO: "+fire+"  ·  HIELO: "+water+"  ·  ENERGÍA: "+energy,w*.30f,h*.51f,1.1f,Color.WHITE);
                for(int i=0;i<slugNames.length;i++)drawText((i==selectedSlug?"▶ ":"")+slugNames[i],w*.25f,h*(.58f-i*.043f),.72f,i==selectedSlug?Color.GREEN:Color.WHITE);
                drawText("CAPTURADAS: "+captured,w*.41f,h*.19f,.9f,Color.WHITE);
                drawText("VOLVER",w*.46f,h*.10f,1.1f,Color.WHITE);
            } else if(screen==4) {
                drawText("CRÉDITOS",w*.44f,h*.67f,1.5f,Color.WHITE);
                drawText("CREACIÓN Y DESARROLLO: SERGIOOFICIAL",w*.29f,h*.51f,1.0f,Color.WHITE);
                drawText("LIBGDX · JAVA · ANDROID",w*.38f,h*.40f,1.0f,Color.WHITE);
                drawText("VOLVER",w*.46f,h*.15f,1.1f,Color.WHITE);
            } else if(screen==5) {
                drawText("MULTIJUGADOR POR RED LOCAL",w*.32f,h*.68f,1.35f,Color.WHITE);
                drawText("CREAR PARTIDA LAN",w*.40f,h*.54f,1.1f,Color.WHITE);
                drawText("UNIRSE A UNA PARTIDA LAN",w*.34f,h*.39f,1.1f,Color.WHITE);
                drawText(lanStatus,w*.30f,h*.25f,.85f,Color.CYAN);
                drawText("VOLVER",w*.46f,h*.12f,1.1f,Color.WHITE);
            } else if(screen==6) {
                drawText("MODO HISTORIA · COMBATES POR NIVELES",w*.22f,h*.68f,1.25f,Color.WHITE);
                drawText("ELIGE UN NIVEL DESBLOQUEADO",w*.32f,h*.58f,.9f,Color.CYAN);
                for(int i=1;i<=10;i++) {
                    int col=(i-1)%2,row=(i-1)/2;
                    float x=w*(col==0?.28f:.58f), y=h*(.48f-row*.105f);
                    boolean open=i<=unlockedLevel;
                    drawText("NIVEL "+i+(open?" · JUGAR":" · BLOQUEADO"),x,y,.82f,open?Color.WHITE:Color.GRAY);
                }
                drawText("VOLVER",w*.46f,h*.10f,1.1f,Color.WHITE);
            }
        } else {
            drawText(heroNames[selectedHero],22,h-24,1.0f,Color.WHITE);
            drawText("VIDA "+(int)health+"   BABOSAS "+captured,22,h-52,.95f,new Color(.72f,1f,.91f,1));
            drawText("FUEGO "+fire+"   HIELO "+water+"   ENERGÍA "+energy,22,h-80,.9f,Color.WHITE);
            drawText(weaponNames[selectedWeapon],w*.42f,h-28,.85f,Color.WHITE);
            if(storyLevel>0) drawText("HISTORIA · NIVEL "+storyLevel,w*.42f,h-58,.78f,Color.CYAN);
            if(levelComplete) drawText("¡NIVEL COMPLETADO! · TOCA PARA CONTINUAR",w*.29f,h*.52f,1.25f,Color.CYAN);
            if(lanRunning)drawText("LAN: "+lanStatus,22,h-108,.8f,Color.CYAN);
            if(paused) {
                batch.end();
                shapes.begin(ShapeRenderer.ShapeType.Filled);
                shapes.setColor(.015f,.035f,.06f,.88f);shapes.rect(w*.28f,h*.20f,w*.44f,h*.52f);
                shapes.end();
                batch.begin();
                drawText(pausePage==0?"PARTIDA EN PAUSA":"AJUSTES",w*.43f,h*.66f,1.4f,Color.WHITE);
                if(pausePage==0) {
                    drawText("REANUDAR",w*.44f,h*.51f,1.1f,Color.CYAN);
                    drawText("AJUSTES",w*.45f,h*.40f,1.0f,Color.WHITE);
                    drawText("VOLVER AL MENÚ",w*.40f,h*.29f,1.0f,Color.WHITE);
                } else {
                    drawText("SONIDO · GRÁFICOS · TEXTURAS",w*.34f,h*.48f,.9f,Color.WHITE);
                    drawText("VOLVER",w*.46f,h*.29f,1.0f,Color.CYAN);
                }
                batch.end();
                return;
            }
            if(inventory) {
                drawText("MOCHILA / ALMACÉN",w*.40f,h*.82f,1.4f,Color.WHITE);
                drawText("BABOSAS CAPTURADAS: "+captured,w*.38f,h*.67f,1.05f,Color.WHITE);
                drawText("FUEGO: "+fire+"   HIELO: "+water+"   ENERGÍA: "+energy,w*.35f,h*.55f,1.0f,Color.WHITE);
                drawText("TOCA LA PARTE INFERIOR PARA CERRAR",w*.32f,h*.22f,.9f,Color.CYAN);
            }
        }
        batch.end();

        shapes.begin(ShapeRenderer.ShapeType.Filled);
        if(menu) {
            // Fondo y tarjetas visibles del menú principal.
            shapes.setColor(.015f,.045f,.075f,.20f);
            shapes.rect(0,0,w,h);
            shapes.setColor(.025f,.12f,.16f,.34f);
            shapes.rect(w*.27f,h*.045f,w*.46f,h*.69f);
            shapes.setColor(.06f,.25f,.27f,.48f);
            shapes.rect(w*.30f,h*.575f,w*.40f,h*.085f);
            shapes.setColor(.035f,.16f,.20f,.42f);
            shapes.rect(w*.30f,h*.455f,w*.40f,h*.075f);
            shapes.rect(w*.30f,h*.355f,w*.40f,h*.075f);
            shapes.rect(w*.30f,h*.255f,w*.40f,h*.075f);
            shapes.rect(w*.30f,h*.155f,w*.40f,h*.075f);
            shapes.rect(w*.30f,h*.065f,w*.40f,h*.065f);
            shapes.setColor(.15f,.82f,.72f,1f);
            shapes.rect(w*.30f,h*.575f,w*.012f,h*.085f);
            shapes.rect(w*.30f,h*.455f,w*.012f,h*.075f);
            shapes.rect(w*.30f,h*.355f,w*.012f,h*.075f);
        } else {
            float baseX=moving?moveOriginX:w*.15f,baseY=moving?moveOriginY:h*.20f;
            shapes.setColor(.02f,.05f,.08f,.62f);shapes.circle(baseX,baseY,JOYSTICK_RADIUS+8);
            shapes.setColor(.10f,.65f,.63f,.32f);shapes.circle(baseX,baseY,JOYSTICK_RADIUS);
            float knobX=moving?moveX:baseX,knobY=moving?moveY:baseY;
            float kdx=knobX-baseX,kdy=knobY-baseY,kd=(float)Math.sqrt(kdx*kdx+kdy*kdy);
            if(kd>JOYSTICK_RADIUS){knobX=baseX+kdx*JOYSTICK_RADIUS/kd;knobY=baseY+kdy*JOYSTICK_RADIUS/kd;}
            shapes.setColor(.15f,.90f,.83f,.78f);shapes.circle(knobX,knobY,25);
            shapes.setColor(.15f,.15f,.19f,.55f);
            shapes.circle(w*.87f,h*.39f,34);shapes.circle(w*.87f,h*.59f,34);
            shapes.setColor(.35f,.85f,.78f,.35f);shapes.rect(w*.035f,h*.83f,w*.12f,h*.07f);
            shapes.setColor(.04f,.08f,.12f,.82f);shapes.circle(w*.94f,h*.91f,31);
            shapes.setColor(.55f,1f,.91f,1);shapes.circle(w*.94f,h*.94f,3.5f);shapes.circle(w*.94f,h*.91f,3.5f);shapes.circle(w*.94f,h*.88f,3.5f);
        }
        shapes.end();
        if(!menu && !paused) {
            batch.begin();
            drawText("MOCHILA",w*.045f,h*.87f,.75f,Color.WHITE);
            drawText("CAPTURAR",w*.81f,h*.38f,.72f,Color.WHITE);
            drawText("SALTAR",w*.83f,h*.59f,.72f,Color.WHITE);
            batch.end();
        }
    }

    @Override public void resize(int width,int height) {
        camera.viewportWidth=width;camera.viewportHeight=height;camera.update();
    }

    private void startLanHost() {
        stopLan();lanStatus="Creando sala...";
        lanThread=new Thread(()->{
            try {
                lanServer=new ServerSocket();lanServer.setReuseAddress(true);lanServer.bind(new InetSocketAddress(47777));
                lanStatus="Sala: "+getLanIp()+":47777 · esperando jugador";lanRunning=true;
                Socket peer=lanServer.accept();lanSocket=peer;lanStatus="Jugador conectado";lanExchange(peer,true);
            } catch(Exception e) {lanStatus="Error LAN: "+e.getMessage();lanRunning=false;}
        },"SlugTerra-LAN-Host");
        lanThread.setDaemon(true);lanThread.start();
    }
    private void joinLan() {
        Gdx.input.getTextInput(new com.badlogic.gdx.Input.TextInputListener() {
            public void input(String ip) {
                stopLan();lanStatus="Conectando...";
                lanThread=new Thread(()->{
                    try {
                        Socket peer=new Socket();peer.connect(new InetSocketAddress(ip.trim(),47777),5000);
                        lanSocket=peer;lanRunning=true;lanStatus="Conectado a "+ip.trim();lanExchange(peer,false);
                    } catch(Exception e) {lanRunning=false;lanStatus="No se pudo conectar: "+e.getMessage();}
                },"SlugTerra-LAN-Client");
                lanThread.setDaemon(true);lanThread.start();
            }
            public void canceled() {}
        },"IP del anfitrión","192.168.1.100","IP del teléfono que creó la partida");
    }
    private void lanExchange(Socket peer,boolean host) {
        try(BufferedReader in=new BufferedReader(new InputStreamReader(peer.getInputStream()));
            PrintWriter out=new PrintWriter(peer.getOutputStream(),true)) {
            while(!peer.isClosed()&&!Thread.currentThread().isInterrupted()) {
                String line;
                if(host) {line=in.readLine();if(line==null)break;parseRemote(line);out.println(px+","+pz+","+yaw+","+selectedHero);}
                else {out.println(px+","+pz+","+yaw+","+selectedHero);line=in.readLine();if(line==null)break;parseRemote(line);}
            }
        } catch(Exception e) {lanStatus="Conexión LAN cerrada";}
        finally {lanRunning=false;try{peer.close();}catch(Exception ignored){}}
    }
    private String getLanIp() {
        try {
            Enumeration<NetworkInterface> nets=NetworkInterface.getNetworkInterfaces();
            while(nets.hasMoreElements()) {
                NetworkInterface n=nets.nextElement();if(!n.isUp()||n.isLoopback())continue;
                Enumeration<java.net.InetAddress> addrs=n.getInetAddresses();
                while(addrs.hasMoreElements()) {
                    java.net.InetAddress a=addrs.nextElement();
                    if(a instanceof Inet4Address&&!a.isLoopbackAddress())return a.getHostAddress();
                }
            }
        } catch(Exception ignored) {}
        return "IP no disponible";
    }
    private void parseRemote(String line) {
        try {String[] v=line.split(",");if(v.length>=2){remoteX=MathUtils.clamp(Float.parseFloat(v[0]),-55,55);remoteZ=MathUtils.clamp(Float.parseFloat(v[1]),-55,55);if(v.length>=3)remoteYaw=Float.parseFloat(v[2]);if(v.length>=4)remoteHero=MathUtils.clamp(Integer.parseInt(v[3]),0,4);}}
        catch(Exception ignored) {}
    }
    private void stopLan() {
        lanRunning=false;
        try {if(lanSocket!=null)lanSocket.close();}catch(Exception ignored){}
        try {if(lanServer!=null)lanServer.close();}catch(Exception ignored){}
        if(lanThread!=null)lanThread.interrupt();
        lanSocket=null;lanServer=null;
    }

    @Override public void dispose() {
        stopLan();
        if(blasters!=null)blasters.dispose();
        models.dispose();batch.dispose();shapes.dispose();font.dispose();
        if(fontGenerator!=null)fontGenerator.dispose();
        for(SceneAsset asset:importedAssets)asset.dispose();
        importedAssets.clear();importedWorld.clear();
        for(Model m:owned)m.dispose();
        for(Texture t:ownedTextures)t.dispose();
    }
}