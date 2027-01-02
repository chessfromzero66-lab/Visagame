package com.my.sicachess;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Squad Battle without any Android code, so it can be tested. */
final class BattleRules {
    static final String[] POWERS = {"Thunder Strike", "Eagle Focus", "Blaze Dash", "Fire Ring"};
    static final String[] POWER_HELP = {
            "Lightning takes 90 HP from every enemy near you, freezes them and gives you a full vest.",
            "For 6 seconds: double damage, no spread and no reloading.",
            "A long dash that cannot be hit, then 5 seconds of speed and faster firing.",
            "A ring of fire takes 110 HP from close enemies and gives you 100 HP."};
    static final float[] POWER_WAIT = {15, 18, 12, 16};

    static final String[] GUNS = {"MP40", "AK", "M1887", "AWM"};
    static final float[] DAMAGE = {20, 30, 24, 160};
    static final float[] DELAY = {0.09f, 0.13f, 0.7f, 1.4f};
    static final int[] MAGAZINE = {32, 30, 2, 5};
    static final float[] RELOAD = {1.4f, 1.8f, 1.6f, 2.4f};
    static final float[] RANGE = {400, 540, 250, 850};
    static final float[] SPREAD = {0.06f, 0.035f, 0.16f, 0.004f};
    static final int[] PELLETS = {1, 1, 6, 1};

    static final String[] SHOP = {"AK", "M1887", "AWM", "Vest", "Medkit", "Ice Wall", "Frag Grenade"};
    static final int[] PRICE = {600, 500, 900, 400, 150, 200, 300};
    static final int START_COINS = 800, WIN_COINS = 900, LOSE_COINS = 600, KILL_COINS = 200;
    static final float HP = 200, BODY = 17, HEAD = 5, HEADSHOT = 1.8f, DOWN_HP = 60, DOWN_TIME = 12;
    static final float REVIVE_TIME = 3, SELF_REVIVE_TIME = 5, MY_DOWN_TIME = 30, MEDKIT_TIME = 2, GRENADE_TIME = 0.9f, GRENADE_AREA = 120;
    static final float GRENADE_DAMAGE = 130, GRENADE_RANGE = 380;

    static final class Gear {
        int coins = START_COINS, gun = 0, medkits = 2, walls = 3, grenades = 1;
        float vest;

        Gear copy() {
            Gear g = new Gear();
            g.coins = coins;
            g.gun = gun;
            g.medkits = medkits;
            g.walls = walls;
            g.grenades = grenades;
            g.vest = vest;
            return g;
        }

        boolean buy(int item) {
            if (item < 0 || item >= PRICE.length || coins < PRICE[item]) return false;
            if (item < 3) {
                if (gun == item + 1) return false;
                gun = item + 1;
            } else if (item == 3) {
                if (vest >= 100) return false;
                vest = 100;
            } else if (item == 4) {
                if (medkits >= 4) return false;
                medkits++;
            } else if (item == 5) {
                if (walls >= 5) return false;
                walls++;
            } else {
                if (grenades >= 3) return false;
                grenades++;
            }
            coins -= PRICE[item];
            return true;
        }
    }

    static final class Player {
        String name;
        int team, power, kills, ammo;
        boolean human, out, down;
        float x, y, hp = HP, aimX = 1, aimY, walk;
        Gear gear = new Gear();
        float wait, reload, powerWait, downLeft, downHp, revive, medkit, dash, fast, focus, stun;
        float flash, hurt, botThink, strafe = 1, seen, wanderX, wanderY, stuck;

        /** The human may get up alone once in each match or round. */
        boolean selfUsed;
        float selfRevive;

        boolean standing() {
            return !out && !down;
        }

        boolean canGetUpAlone() {
            return human && !out && (!selfUsed || selfRevive > 0);
        }

        /** Keeps the team in the game. */
        boolean alive() {
            return standing() || down && canGetUpAlone();
        }
    }

    static final class Box {
        final float x, y, w, h;
        Box(float x, float y, float w, float h) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
        }
        boolean hits(float px, float py, float r) {
            float cx = Math.max(x, Math.min(px, x + w)), cy = Math.max(y, Math.min(py, y + h));
            return (px - cx) * (px - cx) + (py - cy) * (py - cy) < r * r;
        }
        /** Distance along a ray (unit direction) to this hut, or a huge number. */
        float ray(float ox, float oy, float dx, float dy) {
            float near = 0, far = Float.MAX_VALUE;
            if (Math.abs(dx) < 1e-6f) {
                if (ox < x || ox > x + w) return Float.MAX_VALUE;
            } else {
                float a = (x - ox) / dx, b = (x + w - ox) / dx;
                near = Math.max(near, Math.min(a, b));
                far = Math.min(far, Math.max(a, b));
            }
            if (Math.abs(dy) < 1e-6f) {
                if (oy < y || oy > y + h) return Float.MAX_VALUE;
            } else {
                float a = (y - oy) / dy, b = (y + h - oy) / dy;
                near = Math.max(near, Math.min(a, b));
                far = Math.min(far, Math.max(a, b));
            }
            return near <= far ? near : Float.MAX_VALUE;
        }
    }

    /** An ice wall: a short thick line that stops walking and bullets. */
    static final class Wall {
        float x1, y1, x2, y2, hp = 300, life = 20;

        float distance(float px, float py) {
            float dx = x2 - x1, dy = y2 - y1;
            float t = ((px - x1) * dx + (py - y1) * dy) / Math.max(1, dx * dx + dy * dy);
            t = Math.max(0, Math.min(1, t));
            return (float) Math.hypot(px - x1 - t * dx, py - y1 - t * dy);
        }

        float ray(float ox, float oy, float dx, float dy) {
            float ex = x2 - x1, ey = y2 - y1;
            float cross = dx * ey - dy * ex;
            if (Math.abs(cross) < 1e-6f) return Float.MAX_VALUE;
            float t = ((x1 - ox) * ey - (y1 - oy) * ex) / cross;
            float u = ((x1 - ox) * dy - (y1 - oy) * dx) / cross;
            return t >= 0 && u >= 0 && u <= 1 ? t : Float.MAX_VALUE;
        }
    }

    static final class Grenade {
        float fromX, fromY, x, y, fuse = GRENADE_TIME;
        Player owner;
    }

    static final class Crate {
        float x, y;
        int item;
    }

    /** Something to draw for a short time: a bullet line, a number, lightning or a blast. */
    static final class Effect {
        static final int TRACER = 0, NUMBER = 1, BOLT = 2, BLAST = 3, FIRE = 4;
        int kind, value;
        boolean head, mine;
        float x, y, x2, y2, life;
    }

    static final int SOUND_SHOT = 1, SOUND_HIT = 2, SOUND_KNOCK = 4, SOUND_BOOM = 8;

    final Random random;
    final float size;
    /** 0 easy, 1 normal, 2 hard */
    final int level;
    final float calm, shrinkTime;
    final List<Player> players = new ArrayList<>();
    final List<Box> huts = new ArrayList<>();
    final List<Wall> walls = new ArrayList<>();
    final List<Grenade> grenades = new ArrayList<>();
    final List<Crate> crates = new ArrayList<>();
    final List<Effect> effects = new ArrayList<>();
    final List<String> feed = new ArrayList<>();
    float time, zone, hitMarker;
    /** Sounds the screen still has to play. */
    int sounds;
    /** -1 while playing, otherwise the winning team (-2 if nobody is left). */
    int winner = -1;

    BattleRules(float size, int level, float calm, float shrinkTime, long seed) {
        this.size = size;
        this.level = level;
        this.calm = calm;
        this.shrinkTime = shrinkTime;
        random = new Random(seed);
        zone = size * 0.75f;
        int count = Math.round(size * size / 130000f);
        for (int i = 0; i < count; i++) {
            float w = 60 + random.nextInt(90), h = 60 + random.nextInt(90);
            huts.add(new Box(80 + random.nextFloat() * (size - 250), 80 + random.nextFloat() * (size - 250), w, h));
        }
    }

    void addCrates(int count) {
        for (int i = 0; i < count; i++) {
            Crate c = new Crate();
            float[] at = freeSpot(size / 2, size / 2, size / 2);
            c.x = at[0];
            c.y = at[1];
            c.item = random.nextInt(SHOP.length);
            crates.add(c);
        }
    }

    float[] freeSpot(float x, float y, float spread) {
        for (int tries = 0; tries < 60; tries++) {
            float px = clamp(x + (random.nextFloat() * 2 - 1) * spread);
            float py = clamp(y + (random.nextFloat() * 2 - 1) * spread);
            if (!blocked(px, py, BODY + 4)) return new float[] {px, py};
            spread += 5;
        }
        return new float[] {clamp(x), clamp(y)};
    }

    Player add(String name, int team, int power, boolean human, float x, float y) {
        Player p = new Player();
        p.name = name;
        p.team = team;
        p.power = power;
        p.human = human;
        float[] at = freeSpot(x, y, 30);
        p.x = at[0];
        p.y = at[1];
        p.wanderX = p.x;
        p.wanderY = p.y;
        p.ammo = MAGAZINE[0];
        players.add(p);
        return p;
    }

    /** Call after changing a player's gun. */
    void equip(Player p, Gear gear) {
        p.gear = gear;
        p.ammo = MAGAZINE[gear.gun];
        p.reload = 0;
    }

    private float clamp(float v) {
        return Math.max(BODY, Math.min(size - BODY, v));
    }

    boolean blocked(float x, float y, float r) {
        for (Box b : huts) if (b.hits(x, y, r)) return true;
        return false;
    }

    /** How far a bullet gets before a hut or a wall, and which wall it was. */
    private float cover(float ox, float oy, float dx, float dy, float far, Wall[] hit) {
        for (Box b : huts) far = Math.min(far, b.ray(ox, oy, dx, dy));
        for (Wall w : walls) {
            float t = w.ray(ox, oy, dx, dy);
            if (t < far) {
                far = t;
                if (hit != null) hit[0] = w;
            }
        }
        return far;
    }

    boolean canSee(float x1, float y1, float x2, float y2) {
        float far = (float) Math.hypot(x2 - x1, y2 - y1);
        if (far < 1) return true;
        return cover(x1, y1, (x2 - x1) / far, (y2 - y1) / far, far, null) >= far;
    }

    void move(Player p, float dx, float dy, float dt) {
        float length = (float) Math.hypot(dx, dy);
        if (p.out || p.stun > 0 || length < 0.05f) return;
        if (length > 1) {
            dx /= length;
            dy /= length;
        }
        float speed = p.down ? 35 : 165;
        if (p.dash > 0) speed = 650;
        else if (p.fast > 0) speed *= 1.5f;
        if (p.medkit > 0) speed *= 0.5f;
        float oldX = p.x, oldY = p.y;
        // Short steps, so a dash cannot jump through a wall.
        int steps = (int) (speed * dt / 6) + 1;
        for (int i = 0; i < steps; i++) {
            float nx = clamp(p.x + dx * speed * dt / steps);
            if (!blocked(nx, p.y, BODY) && !walled(p.x, p.y, nx, p.y)) p.x = nx;
            float ny = clamp(p.y + dy * speed * dt / steps);
            if (!blocked(p.x, ny, BODY) && !walled(p.x, p.y, p.x, ny)) p.y = ny;
        }
        p.walk += (float) Math.hypot(p.x - oldX, p.y - oldY);
    }

    /** True if this step goes into a wall. Stepping away is always allowed. */
    private boolean walled(float x, float y, float nx, float ny) {
        for (Wall w : walls) {
            float next = w.distance(nx, ny);
            if (next < BODY + 5 && next < w.distance(x, y)) return true;
        }
        return false;
    }

    boolean reload(Player p) {
        if (!p.standing() || p.reload > 0 || p.ammo >= MAGAZINE[p.gear.gun]) return false;
        p.reload = RELOAD[p.gear.gun];
        return true;
    }

    /** Instant bullet along the aim. Returns false if the gun was not ready. */
    boolean shoot(Player p, float dx, float dy) {
        float length = (float) Math.hypot(dx, dy);
        if (!p.standing() || p.stun > 0 || winner != -1 || length < 0.001f) return false;
        p.aimX = dx / length;
        p.aimY = dy / length;
        if (p.wait > 0 || p.reload > 0) return false;
        int gun = p.gear.gun;
        if (p.ammo <= 0) {
            reload(p);
            return false;
        }
        boolean focus = p.focus > 0;
        p.wait = DELAY[gun] * (p.fast > 0 ? 0.65f : 1);
        if (!focus) p.ammo--;
        p.medkit = 0;
        p.flash = 0.06f;
        if (p.human) sounds |= SOUND_SHOT;
        for (int i = 0; i < PELLETS[gun]; i++) {
            float spread = focus ? 0 : SPREAD[gun] * (random.nextFloat() * 2 - 1);
            double angle = Math.atan2(p.aimY, p.aimX) + spread;
            bullet(p, (float) Math.cos(angle), (float) Math.sin(angle), DAMAGE[gun] * (focus ? 2 : 1), RANGE[gun]);
        }
        if (p.ammo == 0) reload(p);
        return true;
    }

    private void bullet(Player from, float dx, float dy, float damage, float range) {
        Wall[] wall = new Wall[1];
        float far = cover(from.x, from.y, dx, dy, range, wall);
        Player target = null;
        float sideways = 0;
        for (Player p : players) {
            if (p.team == from.team || p.out || p.dash > 0) continue;
            float rx = p.x - from.x, ry = p.y - from.y;
            float along = rx * dx + ry * dy, side = Math.abs(rx * dy - ry * dx);
            if (along <= 0 || side >= BODY) continue;
            float enter = along - (float) Math.sqrt(BODY * BODY - side * side);
            if (enter < far) {
                far = Math.max(0, enter);
                target = p;
                sideways = side;
            }
        }
        Effect line = effect(Effect.TRACER, from.x + dx * 30, from.y + dy * 30, 0.07f);
        line.x2 = from.x + dx * far;
        line.y2 = from.y + dy * far;
        if (target != null) {
            boolean head = sideways < HEAD;
            if (!from.human) damage *= 0.3f + 0.15f * level;
            hurt(target, head ? damage * HEADSHOT : damage, from, GUNS[from.gear.gun], head);
        } else if (wall[0] != null) {
            wall[0].hp -= damage;
        }
    }

    private Effect effect(int kind, float x, float y, float life) {
        Effect e = new Effect();
        e.kind = kind;
        e.x = x;
        e.y = y;
        e.life = life;
        effects.add(e);
        return e;
    }

    void hurt(Player target, float amount, Player by, String with, boolean head) {
        if (target.out || target.dash > 0) return;
        if (target.gear.vest > 0) {
            float taken = Math.min(target.gear.vest, amount * 0.4f);
            target.gear.vest -= taken;
            amount -= taken;
        }
        int shown = Math.max(1, Math.round(amount));
        if (by != null) {
            Effect number = effect(Effect.NUMBER, target.x + random.nextInt(24) - 12, target.y - 30, 0.7f);
            number.value = shown;
            number.head = head;
            number.mine = by.human;
            if (by.human) {
                hitMarker = 0.18f;
                sounds |= SOUND_HIT;
            }
        }
        target.hurt = 0.15f;
        if (target.down) {
            target.downHp -= amount;
            if (target.downHp <= 0) eliminate(target, by, with, head);
            return;
        }
        target.hp -= amount;
        if (target.hp > 0) return;
        target.hp = 0;
        target.medkit = 0;
        boolean friend = false;
        for (Player p : players) if (p != target && p.team == target.team && p.alive()) friend = true;
        if (friend || target.canGetUpAlone()) {
            target.down = true;
            target.downHp = target.human ? HP : DOWN_HP;
            target.downLeft = target.human ? MY_DOWN_TIME : DOWN_TIME;
            target.revive = 0;
            feed.add((by == null ? "Zone" : by.name) + " [" + with + "] knocked " + target.name);
            sounds |= SOUND_KNOCK;
        } else {
            eliminate(target, by, with, head);
            for (Player p : players) if (p.team == target.team && p.down) eliminate(p, by, with, false);
        }
    }

    private void eliminate(Player p, Player by, String with, boolean head) {
        p.out = true;
        p.down = false;
        p.hp = 0;
        if (by != null) {
            by.kills++;
            by.gear.coins += KILL_COINS;
        }
        feed.add((by == null ? "Zone" : by.name) + " [" + with + "] ✖ " + p.name + (head ? " · headshot" : ""));
        sounds |= SOUND_KNOCK;
    }

    boolean usePower(Player p) {
        if (!p.standing() || p.stun > 0 || p.powerWait > 0 || winner != -1) return false;
        p.powerWait = POWER_WAIT[p.power];
        sounds |= SOUND_BOOM;
        switch (p.power) {
            case 0:
                p.gear.vest = 100;
                for (Player other : players) {
                    if (other.team != p.team && !other.out && Math.hypot(other.x - p.x, other.y - p.y) < 450) {
                        effect(Effect.BOLT, other.x, other.y, 0.6f);
                        other.stun = 1.5f;
                        other.medkit = 0;
                        hurt(other, 90, p, POWERS[0], false);
                    }
                }
                break;
            case 1:
                p.focus = 6;
                p.ammo = MAGAZINE[p.gear.gun];
                p.reload = 0;
                break;
            case 2:
                p.dash = 0.35f;
                p.fast = 5;
                p.ammo = MAGAZINE[p.gear.gun];
                p.reload = 0;
                break;
            default:
                effect(Effect.FIRE, p.x, p.y, 0.6f);
                p.hp = Math.min(HP, p.hp + 100);
                for (Player other : players) {
                    if (other.team != p.team && !other.out && Math.hypot(other.x - p.x, other.y - p.y) < 220) {
                        hurt(other, 110, p, POWERS[3], false);
                    }
                }
        }
        return true;
    }

    boolean useMedkit(Player p) {
        if (!p.standing() || p.medkit > 0 || p.gear.medkits == 0 || p.hp >= HP) return false;
        p.medkit = MEDKIT_TIME;
        return true;
    }

    boolean buildWall(Player p) {
        if (!p.standing() || p.gear.walls == 0 || winner != -1) return false;
        float cx = p.x + p.aimX * 42, cy = p.y + p.aimY * 42;
        Wall w = new Wall();
        w.x1 = cx - p.aimY * 50;
        w.y1 = cy + p.aimX * 50;
        w.x2 = cx + p.aimY * 50;
        w.y2 = cy - p.aimX * 50;
        walls.add(w);
        p.gear.walls--;
        return true;
    }

    /** A grenade is lobbed, so it flies over walls and huts. */
    boolean throwGrenade(Player p, float tx, float ty) {
        if (!p.standing() || p.stun > 0 || p.gear.grenades == 0 || winner != -1) return false;
        float dx = tx - p.x, dy = ty - p.y;
        float far = (float) Math.hypot(dx, dy);
        if (far > GRENADE_RANGE) {
            dx *= GRENADE_RANGE / far;
            dy *= GRENADE_RANGE / far;
        }
        Grenade g = new Grenade();
        g.fromX = p.x;
        g.fromY = p.y;
        g.x = clamp(p.x + dx);
        g.y = clamp(p.y + dy);
        g.owner = p;
        grenades.add(g);
        p.gear.grenades--;
        return true;
    }

    int teamsLeft() {
        List<Integer> teams = new ArrayList<>();
        for (Player p : players) if (p.alive() && !teams.contains(p.team)) teams.add(p.team);
        return teams.size();
    }

    /** One frame. The human's moves and shots are made before calling this. */
    void step(float dt) {
        for (int i = effects.size() - 1; i >= 0; i--) {
            effects.get(i).life -= dt;
            if (effects.get(i).life <= 0) effects.remove(i);
        }
        hitMarker = Math.max(0, hitMarker - dt);
        if (winner != -1) return;
        time += dt;
        if (time > calm) zone = Math.max(60, zone - size * 0.75f / shrinkTime * dt);
        for (Player p : players) {
            if (p.out) continue;
            p.wait = Math.max(0, p.wait - dt);
            p.powerWait = Math.max(0, p.powerWait - dt);
            p.dash = Math.max(0, p.dash - dt);
            p.fast = Math.max(0, p.fast - dt);
            p.focus = Math.max(0, p.focus - dt);
            p.stun = Math.max(0, p.stun - dt);
            p.flash = Math.max(0, p.flash - dt);
            p.hurt = Math.max(0, p.hurt - dt);
            if (p.reload > 0) {
                p.reload -= dt;
                if (p.reload <= 0) p.ammo = MAGAZINE[p.gear.gun];
            }
            if (p.medkit > 0) {
                p.medkit -= dt;
                if (p.medkit <= 0 && p.gear.medkits > 0) {
                    p.gear.medkits--;
                    p.hp = Math.min(HP, p.hp + 120);
                }
            }
            if (!p.human) bot(p, dt);
            if (Math.hypot(p.x - size / 2, p.y - size / 2) > zone) {
                float sting = (time > calm + shrinkTime * 0.6f ? 30 : 12) * dt;
                if (p.down) p.downLeft -= dt;
                else {
                    p.hp -= sting;
                    if (p.hp <= 0) hurt(p, 1, null, "zone", false);
                }
            }
            if (p.standing()) pickUp(p);
        }
        revive(dt);
        explode(dt);
        for (int i = walls.size() - 1; i >= 0; i--) {
            Wall w = walls.get(i);
            w.life -= dt;
            if (w.life <= 0 || w.hp <= 0) walls.remove(i);
        }
        if (teamsLeft() <= 1) {
            winner = -2;
            for (Player p : players) if (p.alive()) winner = p.team;
        }
    }

    private void explode(float dt) {
        for (int i = grenades.size() - 1; i >= 0; i--) {
            Grenade g = grenades.get(i);
            g.fuse -= dt;
            if (g.fuse > 0) continue;
            grenades.remove(i);
            effect(Effect.BLAST, g.x, g.y, 0.4f);
            sounds |= SOUND_BOOM;
            for (Wall w : walls) if (w.distance(g.x, g.y) < GRENADE_AREA) w.hp -= 200;
            for (Player p : players) {
                if (p.team != g.owner.team && Math.hypot(p.x - g.x, p.y - g.y) < GRENADE_AREA) {
                    hurt(p, GRENADE_DAMAGE, g.owner, "Grenade", false);
                }
            }
        }
    }

    private void pickUp(Player p) {
        for (int i = crates.size() - 1; i >= 0; i--) {
            Crate c = crates.get(i);
            if (Math.hypot(c.x - p.x, c.y - p.y) > BODY + 14) continue;
            int coins = p.gear.coins, gun = p.gear.gun;
            // A weaker gun on the ground is left there.
            if (c.item < 3 && c.item + 1 <= gun) continue;
            p.gear.coins = 10000;
            boolean took = p.gear.buy(c.item);
            p.gear.coins = coins;
            if (took) {
                crates.remove(i);
                if (p.gear.gun != gun) equip(p, p.gear);
                if (p.human) feed.add("Picked up " + SHOP[c.item]);
            }
        }
    }

    boolean reviveSelf(Player p) {
        if (!p.down || !p.human || p.selfUsed || winner != -1) return false;
        p.selfUsed = true;
        p.selfRevive = SELF_REVIVE_TIME;
        return true;
    }

    private void getUp(Player p) {
        p.down = false;
        p.selfRevive = 0;
        p.hp = p.human ? 100 : 60;
    }

    private void revive(float dt) {
        for (Player p : players) {
            if (!p.down) continue;
            Player helper = null;
            for (Player other : players) {
                if (other.team == p.team && other.standing()
                        && Math.hypot(other.x - p.x, other.y - p.y) < 45) helper = other;
            }
            if (p.selfRevive > 0) {
                p.selfRevive -= dt;
                if (p.selfRevive <= 0) {
                    getUp(p);
                    feed.add(p.name + " got back up");
                    continue;
                }
            }
            if (helper == null) {
                if (p.selfRevive > 0) continue;
                p.revive = 0;
                p.downLeft -= dt;
                if (p.downLeft <= 0) eliminate(p, null, "bled out", false);
            } else {
                p.revive += dt;
                if (p.revive >= REVIVE_TIME) {
                    getUp(p);
                    feed.add(helper.name + " revived " + p.name);
                }
            }
        }
    }

    private void bot(Player p, float dt) {
        if (p.down) {
            for (Player other : players) {
                if (other.team == p.team && other.standing()) {
                    move(p, other.x - p.x, other.y - p.y, dt);
                    return;
                }
            }
            return;
        }
        p.botThink -= dt;
        if (p.botThink <= 0) {
            p.botThink = 0.6f + random.nextFloat();
            p.strafe = random.nextBoolean() ? 1 : -1;
        }
        Player enemy = null;
        float best = 470;
        for (Player other : players) {
            if (other.team == p.team || other.out || other.down && other.human) continue;
            float d = (float) Math.hypot(other.x - p.x, other.y - p.y);
            // A knocked player is shot only when nobody standing is near.
            if (other.down) d += 300;
            if (d < best && canSee(p.x, p.y, other.x, other.y)) {
                best = d;
                enemy = other;
            }
        }
        float range = RANGE[p.gear.gun];
        if (enemy != null) {
            best = (float) Math.hypot(enemy.x - p.x, enemy.y - p.y);
            p.seen += dt;
            float[] react = {0.9f, 0.55f, 0.3f};
            if (p.powerWait <= 0 && best < 300 && random.nextFloat() < 0.15f * (level + 1) * dt) usePower(p);
            if (best > 140 && random.nextFloat() < 0.04f * (level + 1) * dt) throwGrenade(p, enemy.x, enemy.y);
            if (p.seen > react[level] && best < range) {
                float[] miss = {0.2f, 0.12f, 0.06f};
                double angle = Math.atan2(enemy.y - p.y, enemy.x - p.x) + (random.nextFloat() * 2 - 1) * miss[level];
                shoot(p, (float) Math.cos(angle), (float) Math.sin(angle));
            } else {
                p.aimX = (enemy.x - p.x) / Math.max(1, best);
                p.aimY = (enemy.y - p.y) / Math.max(1, best);
            }
            if (p.hp < 80 && best > 220 && useMedkit(p)) buildWall(p);
        } else {
            p.seen = 0;
            if (p.hp < 130) useMedkit(p);
            if (p.ammo < MAGAZINE[p.gear.gun] / 2) reload(p);
        }
        float toX, toY;
        Player fallen = null, leader = null;
        for (Player other : players) {
            if (other == p || other.team != p.team) continue;
            if (other.down && (other.human || Math.hypot(other.x - p.x, other.y - p.y) < 350)) fallen = other;
            if (other.human && other.standing()) leader = other;
        }
        if (Math.hypot(p.x - size / 2, p.y - size / 2) > zone * 0.85f) {
            toX = size / 2 - p.x;
            toY = size / 2 - p.y;
        } else if (fallen != null) {
            toX = fallen.x - p.x;
            toY = fallen.y - p.y;
            if (Math.hypot(toX, toY) < 35) return;
        } else if (enemy != null) {
            float dx = (enemy.x - p.x) / Math.max(1, best), dy = (enemy.y - p.y) / Math.max(1, best);
            float keep = range * 0.55f;
            float forward = best > keep ? 1 : best < keep * 0.5f ? -1 : 0;
            toX = dx * forward - dy * p.strafe * 0.7f;
            toY = dy * forward + dx * p.strafe * 0.7f;
        } else if (leader != null && Math.hypot(leader.x - p.x, leader.y - p.y) > 120) {
            toX = leader.x - p.x;
            toY = leader.y - p.y;
        } else {
            if (Math.hypot(p.wanderX - p.x, p.wanderY - p.y) < 30) wander(p);
            toX = p.wanderX - p.x;
            toY = p.wanderY - p.y;
        }
        float length = (float) Math.hypot(toX, toY);
        if (length < 0.01f) return;
        toX /= length;
        toY /= length;
        if (p.stuck < 0) {
            p.stuck += dt;
            float keepX = toX;
            toX = -toY * p.strafe;
            toY = keepX * p.strafe;
        }
        float lastX = p.x, lastY = p.y;
        move(p, toX, toY, dt);
        if (enemy == null) {
            p.aimX = toX;
            p.aimY = toY;
        }
        if (p.stuck >= 0) {
            if (p.stun <= 0 && Math.hypot(p.x - lastX, p.y - lastY) < 60 * dt) p.stuck += dt;
            else p.stuck = 0;
            if (p.stuck > 0.3f) {
                p.stuck = -0.9f;
                wander(p);
            }
        }
    }

    private void wander(Player p) {
        float[] at;
        if (!crates.isEmpty() && random.nextBoolean()) {
            Crate c = crates.get(random.nextInt(crates.size()));
            at = new float[] {c.x, c.y};
        } else {
            at = freeSpot(size / 2, size / 2, Math.min(size * 0.4f, zone * 0.6f));
        }
        p.wanderX = at[0];
        p.wanderY = at[1];
    }
}
