package com.sergio.slugterra3d;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.math.Quaternion;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;

/** Tres lanzadores 3D originales, construidos con geometría real y unidos a la cámara. */
public final class BlasterArsenal {
    private static final long ATTR = VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal;
    private final ModelBuilder builder = new ModelBuilder();
    private final Array<Model> owned = new Array<>();
    private final Array<Part>[] designs = new Array[] { new Array<Part>(), new Array<Part>(), new Array<Part>() };

    private static final class Part {
        final ModelInstance instance;
        final Vector3 offset;
        final Quaternion localRotation = new Quaternion();
        Part(Model model, float x, float y, float z) {
            instance = new ModelInstance(model);
            offset = new Vector3(x,y,z);
        }
    }

    public void create() {
        buildClassic();
        buildRapid();
        buildHeavy();
    }

    private Material mat(Color color, boolean glow) {
        Material m = new Material(ColorAttribute.createDiffuse(color));
        if (glow) m.set(ColorAttribute.createEmissive(color.cpy().mul(.72f)));
        return m;
    }
    private Model box(float w,float h,float d,Color c,boolean glow) {
        Model m=builder.createBox(w,h,d,mat(c,glow),ATTR); owned.add(m); return m;
    }
    private Model sphere(float w,float h,float d,Color c,boolean glow) {
        Model m=builder.createSphere(w,h,d,20,16,mat(c,glow),ATTR); owned.add(m); return m;
    }
    private Model cylinder(float w,float h,float d,Color c,boolean glow) {
        Model m=builder.createCylinder(w,h,d,24,mat(c,glow),ATTR); owned.add(m); return m;
    }
    private void b(int id,float w,float h,float d,Color c,float x,float y,float z) {
        designs[id].add(new Part(box(w,h,d,c,false),x,y,z));
    }
    private void g(int id,float w,float h,float d,Color c,float x,float y,float z) {
        designs[id].add(new Part(box(w,h,d,c,true),x,y,z));
    }
    private void s(int id,float w,float h,float d,Color c,float x,float y,float z,boolean glow) {
        designs[id].add(new Part(sphere(w,h,d,c,glow),x,y,z));
    }
    private void cy(int id,float w,float h,float d,Color c,float x,float y,float z,boolean glow) {
        designs[id].add(new Part(cylinder(w,h,d,c,glow),x,y,z));
    }

    // Diseño 1: bláster naranja/azul inspirado en la referencia compartida.
    private void buildClassic() {
        int i=0;
        Color shell=new Color(.075f,.13f,.19f,1), armor=new Color(.12f,.27f,.36f,1);
        Color orange=new Color(.98f,.30f,.045f,1), cyan=new Color(.08f,.88f,1f,1);
        Color metal=new Color(.58f,.68f,.72f,1), dark=new Color(.025f,.045f,.065f,1);
        // Cuerpo compacto y alargado: silueta de lanzador de mano, no un bloque gigante.
        b(i,.48f,.30f,1.18f,shell,0,0,0);
        b(i,.42f,.12f,.92f,armor,0,.19f,-.02f);
        b(i,.40f,.075f,.86f,orange,0,.265f,-.03f);
        b(i,.42f,.075f,.88f,armor,0,-.19f,-.03f);
        // Boca frontal fina con aro luminoso centrado.
        b(i,.52f,.34f,.16f,metal,0,0,-.62f);
        b(i,.39f,.23f,.10f,dark,0,0,-.73f);
        g(i,.25f,.12f,.055f,cyan,0,0,-.79f);
        // Núcleo de energía superior y dos guías laterales.
        s(i,.30f,.22f,.34f,cyan,0,.29f,.10f,true);
        b(i,.07f,.08f,.76f,metal,-.25f,.12f,-.02f);
        b(i,.07f,.08f,.76f,metal,.25f,.12f,-.02f);
        // Empuñadura ergonómica y gatillo visibles en primera persona.
        b(i,.25f,.52f,.30f,dark,.04f,-.37f,.30f);
        b(i,.19f,.38f,.24f,orange,.04f,-.40f,.31f);
        b(i,.34f,.08f,.36f,metal,.04f,-.65f,.32f);
        b(i,.06f,.19f,.07f,cyan,-.10f,-.28f,.13f);
        // Detalles pequeños, sin aletas exageradas.
        s(i,.10f,.10f,.10f,orange,-.20f,.02f,.28f,true);
        s(i,.10f,.10f,.10f,orange,.20f,.02f,.28f,true);
        b(i,.30f,.045f,.18f,metal,0,.22f,.45f);
    }

    // Diseño 2: lanzador rápido compacto, turquesa y violeta, con doble conducto.
    private void buildRapid() {
        int i=1;
        Color teal=new Color(.02f,.62f,.61f,1), cyan=new Color(.10f,1f,.88f,1);
        Color violet=new Color(.34f,.16f,.72f,1), silver=new Color(.65f,.75f,.82f,1);
        Color dark=new Color(.035f,.07f,.12f,1);
        b(i,.70f,.43f,1.28f,dark,0,0,0);
        b(i,.76f,.13f,1.10f,teal,0,.25f,-.04f);
        b(i,.76f,.13f,1.10f,violet,0,-.25f,-.04f);
        b(i,.52f,.30f,.54f,silver,0,.02f,-.08f);
        g(i,.40f,.20f,.06f,cyan,0,.02f,-.38f);
        // Cañones dobles.
        cy(i,.25f,.72f,.25f,silver,-.22f,.02f,-.79f,false);
        cy(i,.25f,.72f,.25f,silver,.22f,.02f,-.79f,false);
        cy(i,.17f,.75f,.17f,cyan,-.22f,.02f,-.82f,true);
        cy(i,.17f,.75f,.17f,cyan,.22f,.02f,-.82f,true);
        s(i,.58f,.58f,.25f,violet,.42f,.02f,.03f,false);
        s(i,.35f,.35f,.22f,cyan,.42f,.02f,-.13f,true);
        b(i,.32f,.68f,.40f,teal,.12f,-.52f,.34f);
        b(i,.40f,.08f,.46f,silver,.12f,-.87f,.34f);
        b(i,.10f,.24f,.10f,violet,-.08f,-.38f,.10f);
        b(i,.14f,.24f,.50f,teal,-.39f,.31f,.32f);
        b(i,.14f,.24f,.50f,teal,.39f,.31f,.32f);
        s(i,.12f,.12f,.12f,cyan,-.34f,-.25f,.43f,true);
        s(i,.12f,.12f,.12f,cyan,.34f,-.25f,.43f,true);
    }

    // Diseño 3: lanzador pesado negro/rojo/dorado, gran cámara y boca reforzada.
    private void buildHeavy() {
        int i=2;
        Color black=new Color(.055f,.065f,.085f,1), graphite=new Color(.20f,.23f,.28f,1);
        Color red=new Color(.78f,.12f,.07f,1), gold=new Color(1f,.55f,.08f,1);
        Color energy=new Color(1f,.30f,.035f,1), silver=new Color(.58f,.62f,.67f,1);
        b(i,1.00f,.58f,1.72f,black,0,0,0);
        b(i,1.05f,.15f,1.55f,red,0,.34f,-.04f);
        b(i,1.05f,.15f,1.55f,gold,0,-.34f,-.04f);
        b(i,.78f,.42f,.65f,graphite,0,.02f,-.18f);
        g(i,.62f,.28f,.08f,energy,0,.02f,-.54f);
        // Boca ancha blindada y aletas laterales.
        b(i,1.16f,.20f,.48f,silver,0,.02f,-.91f);
        b(i,.92f,.12f,.24f,black,0,.02f,-1.18f);
        b(i,.20f,.72f,.64f,red,-.56f,.02f,-.32f);
        b(i,.20f,.72f,.64f,red,.56f,.02f,-.32f);
        cy(i,.88f,.24f,.88f,gold,.56f,.03f,.12f,false);
        cy(i,.68f,.26f,.68f,graphite,.56f,.03f,.04f,false);
        s(i,.43f,.43f,.28f,energy,.56f,.03f,-.12f,true);
        s(i,.20f,.20f,.16f,Color.WHITE,.56f,.03f,-.25f,true);
        b(i,.42f,.92f,.50f,graphite,.20f,-.66f,.43f);
        b(i,.32f,.72f,.40f,black,.20f,-.72f,.43f);
        b(i,.54f,.12f,.62f,silver,.20f,-1.13f,.43f);
        b(i,.12f,.30f,.12f,gold,-.04f,-.48f,.12f);
        b(i,.22f,.24f,.72f,gold,-.48f,.43f,.44f);
        b(i,.22f,.24f,.72f,gold,.48f,.43f,.44f);
        s(i,.16f,.16f,.12f,energy,-.43f,-.31f,.48f,true);
        s(i,.16f,.16f,.12f,energy,.43f,-.31f,.48f,true);
    }

    public void render(ModelBatch batch, Environment environment, PerspectiveCamera camera, int selected) {
        int index=Math.max(0,Math.min(2,selected));
        Vector3 forward=camera.direction.cpy().nor();
        Vector3 up=camera.up.cpy().nor();
        Vector3 right=forward.cpy().crs(up).nor();
        up=right.cpy().crs(forward).nor();
        Quaternion rotation=new Quaternion().setFromAxes(
            right.x,up.x,-forward.x,
            right.y,up.y,-forward.y,
            right.z,up.z,-forward.z);
        Vector3 base=camera.position.cpy().mulAdd(forward,1.05f).mulAdd(right,.56f).mulAdd(up,-.40f);
        for(Part part:designs[index]) {
            Vector3 p=base.cpy().mulAdd(right,part.offset.x).mulAdd(up,part.offset.y).mulAdd(forward,part.offset.z);
            part.instance.transform.set(p,rotation).rotate(part.localRotation);
            batch.render(part.instance,environment);
        }
    }

    public void dispose() {
        for(Model m:owned) m.dispose();
        owned.clear();
        for(Array<Part> parts:designs) parts.clear();
    }
}
