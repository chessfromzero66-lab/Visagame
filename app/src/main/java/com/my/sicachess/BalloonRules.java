package com.my.sicachess;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Water Balloon Battle without any Android code, so it can be tested. */
final class BalloonRules {
    static final String[] HEROES = {"Puyal", "Kaaval", "Kazhugu", "Maayan", "Nizhal", "Akhilesh"};
    static final String[] SKILLS = {"Rush", "Shelter", "Eagle Eye", "Mirror", "Echo", "Thunder Tide"};
    static final String[] HERO_HELP = {
            "Rush: a quick dash that dodges water. After you soak someone you run faster.",
            "Shelter: you and nearby friends get only half as wet. Reviving a friend gives you a shield.",
            "Eagle Eye: your next 3 throws fly faster and wet more. You always throw a bit farther.",
            "Mirror: leaves a copy that fools the computer. You use towels and revive twice as fast.",
            "Echo: shows every rival on the small map for 6 seconds. You start with one extra ice wall.",
            "Thunder Tide: lightning hits nearby rivals and freezes them for a moment, then a wave bursts out. "
                    + "You get a raincoat and always get less wet."};
    static final float[] SKILL_WAIT = {9, 18, 16, 15, 20, 16};

    static final String[] THROWERS = {"Water Pistol", "Water Sniper", "Spray Gun", "Splash Cannon"};
    static final float[] WET = {17, 55, 12, 45};
    static final float[] WAIT = {0.35f, 1.4f, 0.55f, 1.6f};
    static final float[] RANGE = {330, 540, 270, 340};
    static final float[] SPEED = {520, 820, 500, 430};

    static final String[] SHOP = {"Water Sniper", "Spray Gun", "Splash Cannon", "Raincoat", "Towel", "Ice Wall", "Water Bomb"};
    static final int[] PRICE = {600, 500, 700, 400, 150, 200, 300};
    static final int START_COINS = 500, WIN_COINS = 900, LOSE_COINS = 600, SOAK_COINS = 200;
    static final float BODY = 16, DOWN_TIME = 12, REVIVE_TIME = 3, TOWEL_TIME = 2;
    static final float BOMB_TIME = 0.9f, BOMB_AREA = 110, BOMB_WET = 60, BOMB_RANGE = 360;

    static final class Gear {
        int coins = START_COINS, thrower = 0, towels = 1, walls = 2, bombs = 1;
        float coat;

        Gear copy() {
            Gear g = new Gear();
            g.coins = coins;
            g.thrower = thrower;
            g.towels = towels;
            g.walls = walls;
            g.bombs = bombs;
            g.coat = coat;
            return g;
        }

        boolean buy(int item) {
            if (item < 0 || item >= PRICE.length || coins < PRICE[item]) return false;
            if (item < 3) {
                if (thrower == item + 1) return false;
                thrower = item + 1;
            } else if (item == 3) {
                if (coat >= 60) return false;
                coat = 60;
            } else if (item == 4) {
                if (towels >= 3) return false;
                towels++;
            } else if (item == 5) {
                if (walls >= 5) return false;
                walls++;
            } else {
                if (bombs >= 3) return false;
                bombs++;
            }
            coins -= PRICE[item];
            return true;
        }
    }

    static final class Player {
        String name;
        int team, hero, soaks;
        boolean human, out, down;
        float x, y, dry = 100, aimX = 1, aimY;
        Gear gear = new Gear();
        float stun, wait, skillWait, downLeft, revive, towel, rush, fast, shelter, echo;
        int eagle;
        float botThink, strafe = 1, wanderX, wanderY, lastX, lastY, stuck;

        boolean standing() {
            return !out && !down;
        }
    }

    static final class Balloon {
        float x, y, vx, vy, left, wet;
        int type;
        Player owner;
    }

    static final class Box {
        float x, y, w, h;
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
    }

    static final class Wall {
        float x1, y1, x2, y2, hp = 150, life = 15;

        float distance(float px, float py) {
            float dx = x2 - x1, dy = y2 - y1;
            float t = ((px - x1) * dx + (py - y1) * dy) / Math.max(1, dx * dx + dy * dy);
            t = Math.max(0, Math.min(1, t));
            return (float) Math.hypot(px - x1 - t * dx, py - y1 - t * dy);
        }
    }

    static final class Bomb {
        float fromX, fromY, x, y, fuse = BOMB_TIME;
        Player owner;
    }

    static final class Crate {
        float x, y;
        int item;
    }

    static final class Decoy {
        float x, y, life = 4;
        int team;
    }

    final Random random;
    final float size;
    /** 0 easy, 1 normal, 2 hard */
    final int level;
    final boolean shrinking;
    final List<Player> players = new ArrayList<>();
    final List<Balloon> balloons = new ArrayList<>();
    final List<Box> huts = new ArrayList<>();
    final List<Wall> walls = new ArrayList<>();
    final List<Bomb> bombs = new ArrayList<>();
    /** Places where a bomb has just burst, with the time left to draw them. */
    final List<float[]> bursts = new ArrayList<>();
    final List<Crate> crates = new ArrayList<>();
    final List<Decoy> decoys = new ArrayList<>();
    final List<String> news = new ArrayList<>();
    float time, zoneX, zoneY, zone;
    /** Lightning strikes still being drawn: x, y and time left. */
    final List<float[]> bolts = new ArrayList<>();
    /** -1 while playing, otherwise the winning team (-2 if nobody is left). */
    int winner = -1;

    BalloonRules(float size, int level, boolean shrinking, long seed) {
        this.size = size;
        this.level = level;
        this.shrinking = shrinking;
        random = new Random(seed);
        zoneX = size / 2;
        zoneY = size / 2;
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

    Player add(String name, int team, int hero, boolean human, float x, float y) {
        Player p = new Player();
        p.name = name;
        p.team = team;
        p.hero = hero;
        p.human = human;
        float[] at = freeSpot(x, y, 30);
        p.x = at[0];
        p.y = at[1];
        p.wanderX = p.x;
        p.wanderY = p.y;
        if (hero == 4) p.gear.walls++;
        players.add(p);
        return p;
    }

    private float clamp(float v) {
        return Math.max(BODY, Math.min(size - BODY, v));
    }

    boolean blocked(float x, float y, float r) {
        for (Box b : huts) if (b.hits(x, y, r)) return true;
        return false;
    }

    boolean canSee(float x1, float y1, float x2, float y2) {
        float dx = x2 - x1, dy = y2 - y1;
        int steps = (int) (Math.hypot(dx, dy) / 20) + 1;
        for (int i = 1; i < steps; i++) {
            if (blocked(x1 + dx * i / steps, y1 + dy * i / steps, 2)) return false;
        }
        return true;
    }

    /** Move in a direction; dx and dy are between -1 and 1. */
    void move(Player p, float dx, float dy, float dt) {
        float length = (float) Math.hypot(dx, dy);
        if (p.out || p.stun > 0 || length < 0.05f) return;
        if (length > 1) {
            dx /= length;
            dy /= length;
        }
        float speed = p.down ? 35 : 150;
        if (p.rush > 0) speed = 420;
        else if (p.fast > 0) speed *= 1.3f;
        if (p.towel > 0) speed *= 0.5f;
        // Short steps, so a quick dash cannot jump through a wall.
        int steps = (int) (speed * dt / 6) + 1;
        for (int i = 0; i < steps; i++) {
            float nx = clamp(p.x + dx * speed * dt / steps);
            if (!blocked(nx, p.y, BODY) && !walled(p.x, p.y, nx, p.y)) p.x = nx;
            float ny = clamp(p.y + dy * speed * dt / steps);
            if (!blocked(p.x, ny, BODY) && !walled(p.x, p.y, p.x, ny)) p.y = ny;
        }
    }

    /** True if this step goes into an ice wall. Stepping away is always allowed. */
    private boolean walled(float x, float y, float nx, float ny) {
        for (Wall w : walls) {
            float next = w.distance(nx, ny);
            if (next < BODY + 5 && next < w.distance(x, y)) return true;
        }
        return false;
    }

    float range(Player p) {
        return RANGE[p.gear.thrower] * (p.hero == 2 ? 1.15f : 1);
    }

    boolean throwAt(Player p, float dx, float dy) {
        float length = (float) Math.hypot(dx, dy);
        if (!p.standing() || p.stun > 0 || p.wait > 0 || winner != -1 || length < 0.001f) return false;
        dx /= length;
        dy /= length;
        p.aimX = dx;
        p.aimY = dy;
        int type = p.gear.thrower;
        p.wait = WAIT[type];
        p.towel = 0;
        boolean eagle = p.eagle > 0;
        if (eagle) p.eagle--;
        int shots = type == 2 ? 3 : 1;
        for (int i = 0; i < shots; i++) {
            double angle = Math.atan2(dy, dx) + (shots == 3 ? (i - 1) * 0.17 : 0);
            Balloon b = new Balloon();
            b.x = p.x;
            b.y = p.y;
            float speed = SPEED[type] * (eagle ? 1.35f : 1);
            b.vx = (float) Math.cos(angle) * speed;
            b.vy = (float) Math.sin(angle) * speed;
            b.left = range(p);
            b.wet = WET[type] * (eagle ? 1.5f : 1);
            b.type = type;
            b.owner = p;
            balloons.add(b);
        }
        return true;
    }

    boolean useSkill(Player p) {
        if (!p.standing() || p.stun > 0 || p.skillWait > 0 || winner != -1) return false;
        p.skillWait = SKILL_WAIT[p.hero];
        switch (p.hero) {
            case 0: p.rush = 0.35f; break;
            case 1: p.shelter = 6; break;
            case 2: p.eagle = 3; break;
            case 3:
                Decoy d = new Decoy();
                d.x = p.x;
                d.y = p.y;
                d.team = p.team;
                decoys.add(d);
                p.fast = 3;
                break;
            case 4: p.echo = 6; break;
            default:
                p.gear.coat = Math.max(p.gear.coat, 40);
                // Thunder first, then the tide.
                for (Player rival : players) {
                    if (rival.team != p.team && rival.standing()
                            && Math.hypot(rival.x - p.x, rival.y - p.y) < 340) {
                        bolts.add(new float[] {rival.x, rival.y, 0.5f});
                        rival.stun = 1.2f;
                        soak(rival, 20, p);
                    }
                }
                for (int i = 0; i < 16; i++) {
                    double angle = i * Math.PI / 8;
                    Balloon b = new Balloon();
                    b.x = p.x;
                    b.y = p.y;
                    b.vx = (float) Math.cos(angle) * 480;
                    b.vy = (float) Math.sin(angle) * 480;
                    b.left = 280;
                    b.wet = 40;
                    b.owner = p;
                    balloons.add(b);
                }
        }
        return true;
    }

    boolean useTowel(Player p) {
        if (!p.standing() || p.towel > 0 || p.gear.towels == 0 || p.dry >= 100) return false;
        p.towel = p.hero == 3 ? TOWEL_TIME / 2 : TOWEL_TIME;
        return true;
    }

    boolean buildWall(Player p) {
        if (!p.standing() || p.gear.walls == 0 || winner != -1) return false;
        float cx = p.x + p.aimX * 42, cy = p.y + p.aimY * 42;
        Wall w = new Wall();
        w.x1 = cx - p.aimY * 45;
        w.y1 = cy + p.aimX * 45;
        w.x2 = cx + p.aimY * 45;
        w.y2 = cy - p.aimX * 45;
        walls.add(w);
        p.gear.walls--;
        return true;
    }

    /** A bomb is lobbed, so it flies over walls and huts. */
    boolean throwBomb(Player p, float tx, float ty) {
        if (!p.standing() || p.stun > 0 || p.gear.bombs == 0 || winner != -1) return false;
        float dx = tx - p.x, dy = ty - p.y;
        float far = (float) Math.hypot(dx, dy);
        if (far > BOMB_RANGE) {
            dx *= BOMB_RANGE / far;
            dy *= BOMB_RANGE / far;
        }
        Bomb b = new Bomb();
        b.fromX = p.x;
        b.fromY = p.y;
        b.x = clamp(p.x + dx);
        b.y = clamp(p.y + dy);
        b.owner = p;
        bombs.add(b);
        p.gear.bombs--;
        return true;
    }

    private void explode(float dt) {
        for (int i = bursts.size() - 1; i >= 0; i--) {
            bursts.get(i)[2] -= dt;
            if (bursts.get(i)[2] <= 0) bursts.remove(i);
        }
        for (int i = bombs.size() - 1; i >= 0; i--) {
            Bomb b = bombs.get(i);
            b.fuse -= dt;
            if (b.fuse > 0) continue;
            bombs.remove(i);
            bursts.add(new float[] {b.x, b.y, 0.4f});
            for (Wall w : walls) if (w.distance(b.x, b.y) < BOMB_AREA) w.hp -= 100;
            for (Player p : players) {
                if (p.team != b.owner.team && Math.hypot(p.x - b.x, p.y - b.y) < BOMB_AREA) {
                    soak(p, BOMB_WET, b.owner);
                }
            }
        }
    }

    private boolean sheltered(Player p) {
        for (Player other : players) {
            if (other.team == p.team && other.standing() && other.shelter > 0
                    && Math.hypot(other.x - p.x, other.y - p.y) < 160) return true;
        }
        return false;
    }

    void soak(Player target, float amount, Player by) {
        if (!target.standing() || target.rush > 0) return;
        if (sheltered(target)) amount /= 2;
        if (target.hero == 5) amount *= 0.75f;
        if (target.gear.coat > 0) {
            float taken = Math.min(target.gear.coat, amount * 0.6f);
            target.gear.coat -= taken;
            amount -= taken;
        }
        target.dry -= amount;
        if (target.dry > 0) return;
        target.dry = 0;
        target.towel = 0;
        String who = by == null ? "The rain" : by.name;
        if (by != null) {
            by.soaks++;
            by.gear.coins += SOAK_COINS;
            if (by.hero == 0) by.fast = 10;
        }
        boolean friend = false;
        for (Player p : players) if (p != target && p.team == target.team && p.standing()) friend = true;
        if (friend) {
            target.down = true;
            target.downLeft = DOWN_TIME;
            target.revive = 0;
            news.add(who + " knocked down " + target.name);
        } else {
            remove(target, who + " soaked " + target.name + " — out!");
            for (Player p : players) {
                if (p.team == target.team && p.down) remove(p, p.name + " is out");
            }
        }
    }

    private void remove(Player p, String message) {
        p.out = true;
        p.down = false;
        news.add(message);
    }

    int teamsLeft() {
        List<Integer> teams = new ArrayList<>();
        for (Player p : players) if (p.standing() && !teams.contains(p.team)) teams.add(p.team);
        return teams.size();
    }

    /** One step of the match. Human moves and throws are made before calling this. */
    void step(float dt) {
        if (winner != -1) return;
        time += dt;
        if (shrinking) {
            // 20 seconds of calm, then the dry circle closes over about three and a half minutes.
            if (time > 30) zone = Math.max(60, zone - size * 0.75f / 270f * dt);
        }
        for (Player p : players) {
            if (p.out) continue;
            p.wait = Math.max(0, p.wait - dt);
            p.stun = Math.max(0, p.stun - dt);
            p.skillWait = Math.max(0, p.skillWait - dt);
            p.rush = Math.max(0, p.rush - dt);
            p.fast = Math.max(0, p.fast - dt);
            p.shelter = Math.max(0, p.shelter - dt);
            p.echo = Math.max(0, p.echo - dt);
            if (p.towel > 0) {
                p.towel -= dt;
                if (p.towel <= 0 && p.gear.towels > 0) {
                    p.gear.towels--;
                    p.dry = Math.min(100, p.dry + 45);
                }
            }
            if (!p.human) bot(p, dt);
            if (shrinking && Math.hypot(p.x - zoneX, p.y - zoneY) > zone) {
                float rain = (time > 170 ? 12 : 6) * dt;
                if (p.down) p.downLeft -= dt;
                else {
                    p.dry -= rain;
                    if (p.dry <= 0) soak(p, 1, null);
                }
            }
            if (p.standing()) pickUp(p);
        }
        revive(dt);
        for (int i = bolts.size() - 1; i >= 0; i--) {
            bolts.get(i)[2] -= dt;
            if (bolts.get(i)[2] <= 0) bolts.remove(i);
        }
        fly(dt);
        explode(dt);
        for (int i = walls.size() - 1; i >= 0; i--) {
            Wall w = walls.get(i);
            w.life -= dt;
            if (w.life <= 0 || w.hp <= 0) walls.remove(i);
        }
        for (int i = decoys.size() - 1; i >= 0; i--) {
            decoys.get(i).life -= dt;
            if (decoys.get(i).life <= 0) decoys.remove(i);
        }
        if (teamsLeft() <= 1) {
            winner = -2;
            for (Player p : players) if (p.standing()) winner = p.team;
        }
    }

    private void pickUp(Player p) {
        for (int i = crates.size() - 1; i >= 0; i--) {
            Crate c = crates.get(i);
            if (Math.hypot(c.x - p.x, c.y - p.y) > BODY + 14) continue;
            int coins = p.gear.coins;
            p.gear.coins = 10000;
            boolean took = p.gear.buy(c.item);
            p.gear.coins = coins;
            if (took) {
                crates.remove(i);
                if (p.human) news.add("You found: " + SHOP[c.item]);
            }
        }
    }

    private void revive(float dt) {
        for (Player p : players) {
            if (!p.down) continue;
            Player helper = null;
            for (Player other : players) {
                if (other.team == p.team && other.standing()
                        && Math.hypot(other.x - p.x, other.y - p.y) < 45) helper = other;
            }
            if (helper == null) {
                p.revive = 0;
                p.downLeft -= dt;
                if (p.downLeft <= 0) remove(p, p.name + " is out");
            } else {
                p.revive += helper.hero == 3 ? dt * 2 : dt;
                if (p.revive >= REVIVE_TIME) {
                    p.down = false;
                    p.dry = 40;
                    if (helper.hero == 1) helper.gear.coat = Math.max(helper.gear.coat, 30);
                    news.add(helper.name + " revived " + p.name);
                }
            }
        }
    }

    private void fly(float dt) {
        for (int i = balloons.size() - 1; i >= 0; i--) {
            Balloon b = balloons.get(i);
            boolean burst = false;
            float distance = (float) Math.hypot(b.vx, b.vy) * dt;
            int steps = (int) (distance / 8) + 1;
            for (int s = 0; s < steps && !burst; s++) {
                b.x += b.vx * dt / steps;
                b.y += b.vy * dt / steps;
                b.left -= distance / steps;
                if (b.left <= 0 || b.x < 0 || b.y < 0 || b.x > size || b.y > size || blocked(b.x, b.y, 5)) {
                    burst = true;
                }
                for (Wall w : walls) {
                    if (!burst && w.hp > 0 && w.distance(b.x, b.y) < 9) {
                        w.hp -= b.wet;
                        burst = true;
                    }
                }
                for (Player p : players) {
                    if (!burst && p.standing() && p.team != b.owner.team && p.rush <= 0
                            && Math.hypot(p.x - b.x, p.y - b.y) < BODY + 6) {
                        burst = true;
                        if (b.type != 3) soak(p, b.wet, b.owner);
                    }
                }
            }
            if (burst) {
                if (b.type == 3) {
                    for (Player p : players) {
                        if (p.team != b.owner.team && Math.hypot(p.x - b.x, p.y - b.y) < 75) {
                            soak(p, b.wet, b.owner);
                        }
                    }
                }
                balloons.remove(i);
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
        if (p.stun > 0) return;
        p.botThink -= dt;
        if (p.botThink <= 0) {
            p.botThink = 0.6f + random.nextFloat();
            p.strafe = random.nextBoolean() ? 1 : -1;
        }
        Player enemy = null;
        float best = 430;
        for (Player other : players) {
            if (other.team == p.team || !other.standing()) continue;
            float d = (float) Math.hypot(other.x - p.x, other.y - p.y);
            if (d < best && canSee(p.x, p.y, other.x, other.y)) {
                best = d;
                enemy = other;
            }
        }
        float aimAtX = enemy == null ? 0 : enemy.x, aimAtY = enemy == null ? 0 : enemy.y;
        for (Decoy d : decoys) {
            if (d.team != p.team && Math.hypot(d.x - p.x, d.y - p.y) < 430) {
                aimAtX = d.x;
                aimAtY = d.y;
            }
        }
        if (enemy != null) {
            if (p.skillWait <= 0 && random.nextFloat() < 0.4f * dt) useSkill(p);
            if (best > 130 && random.nextFloat() < 0.08f * (level + 1) * dt) throwBomb(p, aimAtX, aimAtY);
            if (best < range(p) && p.wait <= 0 && random.nextFloat() < dt * (level + 1) * 2f) {
                float[] miss = {0.28f, 0.16f, 0.07f};
                double angle = Math.atan2(aimAtY - p.y, aimAtX - p.x) + (random.nextFloat() * 2 - 1) * miss[level];
                throwAt(p, (float) Math.cos(angle), (float) Math.sin(angle));
            }
            if (p.dry < 40 && best > 200) {
                if (useTowel(p)) {
                    p.aimX = (enemy.x - p.x) / best;
                    p.aimY = (enemy.y - p.y) / best;
                    buildWall(p);
                }
            }
        } else if (p.dry < 70) {
            useTowel(p);
        }
        float toX, toY;
        Player fallen = null, leader = null;
        for (Player other : players) {
            if (other == p || other.team != p.team) continue;
            if (other.down && Math.hypot(other.x - p.x, other.y - p.y) < 350) fallen = other;
            if (other.human && other.standing()) leader = other;
        }
        if (shrinking && Math.hypot(p.x - zoneX, p.y - zoneY) > zone * 0.85f) {
            toX = zoneX - p.x;
            toY = zoneY - p.y;
        } else if (fallen != null) {
            toX = fallen.x - p.x;
            toY = fallen.y - p.y;
            if (Math.hypot(toX, toY) < 35) return;
        } else if (enemy != null) {
            float dx = (enemy.x - p.x) / Math.max(1, best), dy = (enemy.y - p.y) / Math.max(1, best);
            float keep = range(p) * 0.65f;
            float forward = best > keep ? 1 : best < keep * 0.6f ? -1 : 0;
            toX = dx * forward - dy * p.strafe * 0.8f;
            toY = dy * forward + dx * p.strafe * 0.8f;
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
        p.lastX = p.x;
        p.lastY = p.y;
        move(p, toX, toY, dt);
        if (p.stuck >= 0) {
            if (Math.hypot(p.x - p.lastX, p.y - p.lastY) < 60 * dt) p.stuck += dt;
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
            float spread = shrinking ? zone * 0.6f : size * 0.4f;
            at = freeSpot(shrinking ? zoneX : size / 2, shrinking ? zoneY : size / 2, spread);
        }
        p.wanderX = at[0];
        p.wanderY = at[1];
    }
}
