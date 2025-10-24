package ui2d;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.*;
import java.util.List;

/** Сцена бою: актори, ефекти, камера, віньєтка та кінематичний фінал. */
public class PlayfieldPanel extends JPanel {

    private final Map<String, GameWindow.ActorView> actors;
    private final java.util.Queue<Runnable> fxQueue;

    // ефекти
    private final List<Projectile>   projectiles = new ArrayList<>();
    private final List<Explosion>    explosions  = new ArrayList<>();
    private final List<HealBeam>     heals       = new ArrayList<>();
    private final List<FloatingText> texts       = new ArrayList<>();
    private final List<DeathPuff>    deaths      = new ArrayList<>();

    // камера / shake
    private double camShakeAmp = 0;
    private long camShakeUntil = 0;

    // банер
    private String banner = null; private long bannerUntil = 0;

    // фон арени (МОЖНА міняти під час роботи)
    private BufferedImage bgFar, bgNear;

    // спрайти дроїдів/кулі (фіксовані)
    private final BufferedImage sprWarrior, sprSniper, sprHealer, sprBullet;

    // кеш масштабованих спрайтів
    private final Map<String, BufferedImage> scaledCache = new HashMap<>();

    // --- Finish cinematic state ---
    private boolean finishing = false;
    private long finishTime = 0;            // мс від старту
    private long finishDuration = 2600;     // загальна тривалість
    private String finishText = "";
    private final java.util.List<Confetti> confettis = new ArrayList<>();

    public PlayfieldPanel(Map<String, GameWindow.ActorView> actors, java.util.Queue<Runnable> fxQueue) {
        this.actors = actors;
        this.fxQueue = fxQueue;
        setBackground(new Color(18,18,20));

        sprWarrior= load("/assets/warrior.png");
        sprSniper = load("/assets/sniper.png");
        sprHealer = load("/assets/healer.png");
        sprBullet = load("/assets/bullet.png");

        // дефолтний скін арени
        setArenaSkin("training");
    }

    /** Міняє фон арени, підвантажуючи два шари: ..._far.png та ..._near.png */
    public void setArenaSkin(String key) {
        BufferedImage far  = load("/assets/arena_" + key + "_far.png");
        BufferedImage near = load("/assets/arena_" + key + "_near.png");
        if (far == null)  far  = load("/assets/arena_far.png");
        if (near == null) near = load("/assets/arena_near.png");
        this.bgFar  = far;
        this.bgNear = near;
        repaint();
    }
    /** Запуск фінальної сцени (банер + конфетті) */
    public void startFinish(String winnerName) {
        finishing = true;
        finishTime = 0;
        finishText = "ПЕРЕМОЖЕЦЬ: " + winnerName;

        // згенерувати конфетті зверху сцени
        confettis.clear();
        java.util.Random r = new java.util.Random();
        int cx = getWidth() == 0 ? 640 : getWidth() / 2;
        int cy = 120;
        for (int i = 0; i < 120; i++) {
            double ang = Math.toRadians(r.nextInt(60) + 60);   // вниз
            double sp  = 140 + r.nextDouble() * 260;
            Color col  = switch (r.nextInt(3)) {
                case 0 -> new Color(255, 200, 90);
                case 1 -> new Color(120, 180, 255);
                default -> new Color(110, 220, 150);
            };
            confettis.add(new Confetti(cx + r.nextInt(300) - 150, cy, ang, sp, col));
        }

        repaint();
    }


    // API
    public void spawnProjectile(int x1,int y1,int x2,int y2,Runnable onHit){ projectiles.add(new Projectile(x1,y1,x2,y2, onHit)); }
    public void explosion(int x,int y){ explosions.add(new Explosion(x,y)); }
    public void spawnHealBeam(int x1,int y1,int x2,int y2){ heals.add(new HealBeam(x1,y1,x2,y2)); }
    public void floatText(String s,int x,int y,Color c){ texts.add(new FloatingText(s,x,y,c)); }
    public void banner(String text){ banner=text; bannerUntil=System.currentTimeMillis()+1600; }
    public void deathAt(int x,int y){ deaths.add(new DeathPuff(x,y)); }
    public void shake(int amplitude, long ms){ camShakeAmp = amplitude; camShakeUntil = System.currentTimeMillis()+ms; }

    public long computeTravelMs(int x1,int y1,int x2,int y2){
        double speed = 420.0; // px/s
        double dist = Math.hypot(x2-x1, y2-y1);
        return Math.max(260, (long)(dist/speed*1000));
    }

    // головний апдейт
    public void tickAndRepaint(double timeScale) {
        Runnable r; while ((r = fxQueue.poll()) != null) r.run();

        double scale = Math.max(0.1, timeScale);
        long dt = (long) (16 * scale);

        projectiles.removeIf(p -> p.tick(dt));
        explosions.removeIf(ex -> ex.tick(dt));
        heals.removeIf(h -> h.tick(dt));
        texts.removeIf(t -> t.tick(dt));
        deaths.removeIf(d -> d.tick(dt));

        if (finishing) {
            finishTime += dt;
            confettis.removeIf(c -> c.tick(dt));
            camShakeUntil = 0;
        }
        repaint();
    }

    @Override protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D gg = (Graphics2D) g;
        gg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth(), h = getHeight();

        if (bgFar != null) gg.drawImage(bgFar, 0, 0, w, h, null);
        if (bgNear!= null) gg.drawImage(bgNear, 0, (int)(h*0.25), w, (int)(h*0.75), null);

        gg.setColor(new Color(40,44,52));
        gg.fillRect(0, h-140, w, 140);

        int sx=0, sy=0;
        if (System.currentTimeMillis() < camShakeUntil) {
            sx = (int)(Math.random()*camShakeAmp - camShakeAmp/2);
            sy = (int)(Math.random()*camShakeAmp - camShakeAmp/2);
        }
        gg.translate(sx,sy);

        for (GameWindow.ActorView a : actors.values()) drawActor(gg, a);
        for (Projectile p : projectiles) p.draw(gg, sprBullet);
        for (Explosion ex : explosions) ex.draw(gg);
        for (HealBeam hBeam : heals) hBeam.draw(gg);
        for (FloatingText t : texts) t.draw(gg);
        for (DeathPuff d : deaths) d.draw(gg);

        gg.translate(-sx,-sy);
        paintVignette(gg, w, h);

        if (banner != null && System.currentTimeMillis()<bannerUntil) {
            gg.setFont(getFont().deriveFont(Font.BOLD, 28f));
            String s = banner;
            int bw = gg.getFontMetrics().stringWidth(s);
            int x = (w-bw)/2;
            gg.setColor(new Color(0,0,0,160));
            gg.fillRoundRect(x-16, 20, bw+32, 44, 16,16);
            gg.setColor(Color.WHITE);
            gg.drawString(s, x, 50);
        }

        if (finishing) {
            float k = Math.min(1f, finishTime / (float) finishDuration);
            gg.setColor(new Color(0, 0, 0, (int) (160 * k)));
            gg.fillRect(0, 0, w, h);
            for (Confetti c : confettis) c.draw(gg);
            gg.setFont(getFont().deriveFont(Font.BOLD, 34f + 6f * k));
            int tw = gg.getFontMetrics().stringWidth(finishText);
            int tx = (w - tw) / 2;
            int ty = (int) (h * 0.35);
            gg.setColor(new Color(0, 0, 0, (int) (180 * k)));
            gg.fillRoundRect(tx - 22, ty - 34, tw + 44, 56, 18, 18);
            gg.setColor(Color.WHITE);
            gg.drawString(finishText, tx, ty);
            gg.setPaint(new GradientPaint(0, h - 220, new Color(0,0,0,0),
                    0, h, new Color(0,0,0,130)));
            gg.fillRect(0, h - 220, w, 220);
        }
    }

    private void paintVignette(Graphics2D g, int w, int h) {
        Paint old = g.getPaint();
        RadialGradientPaint rg = new RadialGradientPaint(
                new Point(w/2, h/2), Math.max(w, h),
                new float[]{0.0f, 0.9f, 1.0f},
                new Color[]{new Color(0,0,0,0), new Color(0,0,0,40), new Color(0,0,0,120)});
        g.setPaint(rg);
        g.fillRect(0,0,w,h);
        g.setPaint(old);
    }

    // ===== масштабування спрайтів з кешем =====
    private BufferedImage scaled(BufferedImage src, int w, int h, boolean flipX) {
        if (src == null) return null;
        String key = (src.hashCode()) + ":" + w + "x" + h + ":" + flipX;
        BufferedImage hit = scaledCache.get(key);
        if (hit != null) return hit;

        BufferedImage dst = new BufferedImage(w, h, BufferedImage.TRANSLUCENT);
        Graphics2D g2 = dst.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        double sx = w / (double) src.getWidth();
        double sy = h / (double) src.getHeight();
        AffineTransform tx = new AffineTransform();
        if (flipX) { tx.translate(w, 0); tx.scale(-sx, sy); }
        else       { tx.scale(sx, sy); }
        g2.drawImage(src, tx, null);
        g2.dispose();

        scaledCache.put(key, dst);
        return dst;
    }

    // ——— актор + HP під ним ———
    private void drawActor(Graphics2D g, GameWindow.ActorView a) {
        final int w = 72, h = 72;

        BufferedImage spr = switch (a.type()) {
            case "Warrior" -> sprWarrior;
            case "Sniper"  -> sprSniper;
            case "Healer"  -> sprHealer;
            default        -> null;
        };

        int x = a.x - w/2, y = a.y - h/2;

        if (spr != null) {
            BufferedImage draw = scaled(spr, w, h, a.dir == -1);
            g.drawImage(draw, x, y, null);
        } else {
            g.setColor(a.dir==1 ? new Color(80,180,255) : new Color(255,130,90));
            g.fillRoundRect(x, y, w, h, 14,14);
            g.setColor(Color.BLACK); g.drawRoundRect(x, y, w, h, 14,14);
        }

        g.setFont(getFont().deriveFont(Font.BOLD, 14f));
        String name = a.name();
        int nw = g.getFontMetrics().stringWidth(name);
        g.setColor(new Color(0,0,0,160));
        g.fillRoundRect(a.x - nw/2 -6, y - 22, nw+12, 18, 10,10);
        g.setColor(Color.WHITE); g.drawString(name, a.x - nw/2, y - 9);

        int barW=100, barH=10, bx=a.x-barW/2, by=y+h+8;
        double k = Math.max(0, Math.min(1.0, a.hp/(double)a.maxHp()));
        g.setColor(new Color(0,0,0,140)); g.fillRoundRect(bx-1,by-1,barW+2,barH+2, 6,6);
        g.setColor(new Color(60,60,70));  g.fillRoundRect(bx,by,barW,barH, 6,6);
        g.setColor(new Color((int)((1-k)*220),(int)(k*190),0)); g.fillRoundRect(bx,by,(int)(barW*k),barH, 6,6);
        g.setColor(Color.WHITE); g.drawString(a.hp + "/" + a.maxHp(), bx+barW/2-20, by+barH+12);
    }

    // ===== ефекти =====
    private static class Projectile {
        private static final double SPEED = 420.0; // px/s
        private double px,py,vx,vy, t=0,T;
        private final Runnable onHit;

        Projectile(int x1,int y1,int x2,int y2,Runnable onHit){
            this.px=x1; this.py=y1; this.onHit=onHit;
            double dx=x2-x1, dy=y2-y1, L=Math.hypot(dx,dy);
            this.T = Math.max(200, (L/SPEED)*1000.0);
            this.vx = dx/T; this.vy = dy/T;
        }
        boolean tick(long dt){ t+=dt; px+=vx*dt; py+=vy*dt; if(t>=T){ if(onHit!=null) onHit.run(); return true;} return false; }
        void draw(Graphics2D g, BufferedImage bullet){
            if (bullet!=null) g.drawImage(bullet, (int)px-8,(int)py-8,16,16,null);
            else { g.setColor(new Color(255,220,120)); g.fillOval((int)px-5,(int)py-5,10,10); }
        }
    }

    private static class Explosion {
        private final List<Particle> ps = new ArrayList<>();
        Explosion(int x,int y){ Random r=new Random();
            for(int i=0;i<28;i++){
                double ang=r.nextDouble()*2*Math.PI, sp=180+r.nextDouble()*260, life=550+r.nextInt(450);
                ps.add(new Particle(x,y,ang,sp,life));
            } }
        boolean tick(long dt){ ps.forEach(p->p.tick(dt)); ps.removeIf(Particle::dead); return ps.isEmpty(); }
        void draw(Graphics2D g){ for(Particle p:ps) p.draw(g); }
        private static class Particle {
            double x,y,vx,vy,life,age=0;
            Particle(int x0,int y0,double ang,double sp,double lifeMs){ x=x0;y=y0; vx=Math.cos(ang)*sp/1000.0; vy=Math.sin(ang)*sp/1000.0; life=lifeMs; }
            void tick(long dt){ age+=dt; x+=vx*dt; y+=vy*dt; }
            boolean dead(){ return age>=life; }
            void draw(Graphics2D g){ float k=(float)Math.max(0,1.0-age/(float)life); g.setColor(new Color(1f,0.6f,0f,k)); g.fillOval((int)x-3,(int)y-3,6,6); }
        }
    }

    private static class HealBeam {
        double x1,y1,x2,y2,t=0, T=900;
        HealBeam(int x1,int y1,int x2,int y2){ this.x1=x1; this.y1=y1; this.x2=x2; this.y2=y2; }
        boolean tick(long dt){ t+=dt; return t>=T; }
        void draw(Graphics2D g){ float k=(float)(1.0 - t/T); Stroke old=g.getStroke();
            g.setStroke(new BasicStroke(6f)); g.setColor(new Color(0f,0.9f,0.3f, 0.6f*k)); g.drawLine((int)x1,(int)y1,(int)x2,(int)y2); g.setStroke(old); }
    }

    private static class FloatingText {
        String s; double x,y; Color c; long t=0, T=1200;
        FloatingText(String s,int x,int y,Color c){ this.s=s; this.x=x; this.y=y; this.c=c; }
        boolean tick(long dt){ t+=dt; y -= dt*0.05; return t>=T; }
        void draw(Graphics2D g){ float a=(float)Math.max(0,1.0 - t/(float)T); g.setFont(g.getFont().deriveFont(Font.BOLD,16f));
            g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), (int)(255*a))); g.drawString(s, (int)x, (int)y); }
    }

    private static class DeathPuff {
        private final List<Cloud> cs = new ArrayList<>(); private long t=0, T=1100;
        DeathPuff(int x,int y){ Random r=new Random();
            for(int i=0;i<10;i++){ double ang=r.nextDouble()*2*Math.PI, sp=60+r.nextDouble()*120; cs.add(new Cloud(x,y,ang,sp)); } }
        boolean tick(long dt){ t+=dt; cs.forEach(c->c.tick(dt)); return t>=T; }
        void draw(Graphics2D g){ float a=(float)Math.max(0,1.0 - t/(float)T);
            for(Cloud c:cs) c.draw(g, a); }
        static class Cloud { double x,y,vx,vy,sz=12;
            Cloud(int x0,int y0,double ang,double sp){ x=x0;y=y0; vx=Math.cos(ang)*sp/1000.0; vy=Math.sin(ang)*sp/1000.0; }
            void tick(long dt){ x+=vx*dt; y+=vy*dt; sz+=dt*0.012; }
            void draw(Graphics2D g,float a){ g.setColor(new Color(180,180,180,(int)(140*a))); g.fillOval((int)(x-sz/2),(int)(y-sz/2),(int)sz,(int)sz); }
        }
    }

    private static class Confetti {
        double x, y, vx, vy, rot = 0, vr, life = 3200, age = 0;
        final Color color;
        final int size;
        Confetti(int x, int y, double ang, double speed, Color color) {
            this.x = x; this.y = y;
            this.vx = Math.cos(ang) * speed / 1000.0;
            this.vy = Math.sin(ang) * speed / 1000.0;
            this.vr = (Math.random() - 0.5) * 0.01;
            this.color = color;
            this.size = 8 + (int)(Math.random()*6);
        }
        boolean tick(long dt) {
            age += dt; vy += 0.0005 * dt; vx *= 0.999; vy *= 0.999; rot += vr * dt; x += vx * dt; y += vy * dt;
            return age >= life;
        }
        void draw(Graphics2D g) {
            float a = (float)Math.max(0, 1.0 - age / (float)life);
            g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), (int)(255 * a)));
            Polygon p = new Polygon();
            int s = size;
            p.addPoint((int)x,       (int)(y - s));
            p.addPoint((int)(x + s), (int)y);
            p.addPoint((int)x,       (int)(y + s));
            p.addPoint((int)(x - s), (int)y);
            g.fillPolygon(p);
        }
    }

    // завантаження ресурсів
    private BufferedImage load(String path) {
        try (InputStream is = getClass().getResourceAsStream(path)) {
            if (is==null) return null;
            return ImageIO.read(is);
        }
        catch (Exception ignored) { return null; }
    }
}
