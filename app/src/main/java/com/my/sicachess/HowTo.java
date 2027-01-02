package com.my.sicachess;

import android.app.Activity;
import android.app.AlertDialog;

/** The "How to Play" sheet shown before every game. */
final class HowTo {
    static final String PASS_BOMB = "Players: 2 to 10\n\n"
            + "1. Add the player names and choose Easy or Hard topics.\n"
            + "2. Start the round. A hidden timer begins.\n"
            + "3. Say something that fits the topic, then pass the phone.\n"
            + "4. Whoever is holding it when the bomb explodes loses the round.";
    static final String SECRET_WORD = "Pass-and-play, or 1 against the computer.\n\n"
            + "1. Each player secretly sees their own word.\n"
            + "2. Talk together. Try not to say your word.\n"
            + "3. Count each time someone says their word (with the buttons or the mic).\n"
            + "4. You may call out and guess another player's word.\n"
            + "5. The results show the counts and who wins.";
    static final String CHESS = "Normal chess: checkmate the other king.\n\n"
            + "Choose a computer bot, a friend on this phone, two phones nearby, or online.\n"
            + "Secret Queen: each side secretly picks one pawn that can also move like a queen. "
            + "It shows itself when it uses that power.\n\n"
            + "Do not use hints or the coach against a real person.";
    static final String WEREWOLF = "Players: 5 to 10\n\n"
            + "1. Each player secretly sees a role: Werewolf, Villager, Seer or Doctor.\n"
            + "2. Night: pass the phone round. Werewolves pick a victim, the Seer checks one player, "
            + "the Doctor protects one player. Villagers just tap.\n"
            + "3. Day: see who is out, then talk and accuse.\n"
            + "4. Vote one suspect out. A tie removes nobody.\n"
            + "5. Villagers win when all wolves are out. Wolves win when they equal or outnumber the rest.";
    static final String SPY = "Players: 3 to 10\n\n"
            + "1. Everyone except one Spy sees the same secret place.\n"
            + "2. Take turns asking each other questions about the place. Do not make it too obvious.\n"
            + "3. The Spy may stop the game at any time and guess the place.\n"
            + "4. Or vote for who you think the Spy is.\n"
            + "5. Players win by voting out the Spy. The Spy wins by guessing the place, or if the vote is wrong.\n"
            + "6. If a player who is not the Spy taps \"I am the Spy\", the players lose the round.";
    static final String UNDERCOVER = "Players: 4 to 10\n\n"
            + "1. Civilians get one word. Undercover players get a similar word. Mr. White gets no word.\n"
            + "2. Each player says one word or short phrase as a clue.\n"
            + "3. Talk, then vote one player out.\n"
            + "4. If Mr. White is voted out, he gets one guess at the Civilians' word.\n"
            + "5. Civilians win by removing all the others. The others win if only one Civilian is left.";
    static final String FAKER = "Players: 3 to 10\n\n"
            + "1. Everyone sees a grid of 16 words. All except the Faker learn the secret word.\n"
            + "2. Each player gives one one-word clue.\n"
            + "3. Talk and vote for the Faker.\n"
            + "4. A caught Faker can still win by picking the secret word from the grid.\n"
            + "5. Players win only if they catch the Faker and the guess is wrong.";

    static final String IMPOSTOR = "Players: 3 to 10\n\n"
            + "1. Everyone sees the topic. All except one Impostor also see the secret word.\n"
            + "2. Take turns giving clues about the word without making it too obvious.\n"
            + "3. Vote for the odd one out.\n"
            + "4. If the Impostor is caught, everyone else scores. If not, the Impostor scores.";
    static final String SCORING = "\n\nPoints: winners get 1 each, and a hidden player who wins gets 2. "
            + "Rounds go on until you tap End session.";

    static final String FORBIDDEN = "Players: 2 to 8. There is no skip\n\n"
            + "1. Take the phone one at a time.\n"
            + "2. Describe the word so the others can guess it.\n"
            + "3. Do not say the listed words or the word itself.\n"
            + "4. Each guess is 1 point. Saying a forbidden word loses 1.\n"
            + "5. After everyone has had 60 seconds, most points wins.";
    static final String QUIZ = "Players: 2 to 8\n\n"
            + "1. Take turns. Each player gets 5 questions.\n"
            + "2. Choose an answer within 20 seconds.\n"
            + "3. Most correct answers wins.";
    static final String CHAIN = "Players: 2 to 8\n\n"
            + "1. Type an English word that starts with the last letter of the word before.\n"
            + "2. No word may be used twice. You have 30 seconds.\n"
            + "3. If time runs out you are out.\n"
            + "4. Others can tap \"not a real word\". SicaGames checks its word list: if the word is not there, "
            + "the writer is out. Names of people and places do not count.\n"
            + "5. The last player left wins. You can also play against the computer.";
    static final String PALLANGUZHI = "Players: 2 (one simple round; village rules differ)\n\n"
            + "1. Each side has 7 pits with 5 seeds.\n"
            + "2. Tap your pit. Its seeds go one by one into the next pits.\n"
            + "3. Then the seeds of the following pit are picked up and moved on.\n"
            + "4. When the following pit is empty, you take the seeds of the pit after it.\n"
            + "5. A pit that reaches 4 seeds is taken at once (pasu).\n"
            + "6. The game ends when a player cannot move. Seeds left go to the side they are on. Most seeds wins.";
    static final String SNAKES = "Players: 2 to 4\n\n"
            + "1. Roll the dice and move forward.\n"
            + "2. Green lines are ladders and take you up. Red lines are snakes and take you down. "
            + "The round dot is where each one starts.\n"
            + "3. A six gives another roll.\n"
            + "4. Reach square 100 with the exact number to win.";
    static final String DOTS = "Players: 2 to 4\n\n"
            + "1. Take turns drawing one line between two dots.\n"
            + "2. If you close a box it is yours, and you go again.\n"
            + "3. When all boxes are taken, most boxes wins.";

    static final String WHOAMI = "Players: 2 to 8, or you against the computer\n\n"
            + "1. Read the clue and choose the person.\n"
            + "2. Right on the first clue is 3 points, on the second 2, on the third 1.\n"
            + "3. Each player gets 5 turns. Most points wins.";
    static final String TIMELINE = "Players: 2 to 8, or you against the computer\n\n"
            + "1. Tap four events from the oldest to the newest.\n"
            + "2. Each event in its right place is 1 point.\n"
            + "3. Each player gets 3 turns. Most points wins.";
    static final String HISTORY_QUIZ = "Players: 2 to 8, or you against the computer\n\n"
            + "1. Take turns. Each player gets 5 history questions.\n"
            + "2. Choose within 20 seconds. Most correct answers wins.";
    static final String MAP = "Players: 2 to 8, or you against the computer\n\n"
            + "1. Read the name of a famous place.\n"
            + "2. Choose the Indian state where it is.\n"
            + "3. Each player gets 5 turns. Most points wins.";

    static void show(Activity activity, String game, String rules, Runnable play) {
        new AlertDialog.Builder(activity)
                .setTitle("How to Play: " + game)
                .setMessage(rules)
                .setPositiveButton(play == null ? "OK" : "Play", (d, w) -> {
                    if (play != null) play.run();
                })
                .setNegativeButton(play == null ? null : "Back", null)
                .show();
    }

    static final String BATTLE = "You are Akhilesh. Your squad: Ajith, Vijay and Surya. Offline.\n\n"
            + "1. Move with your left thumb.\n"
            + "2. Hold FIRE to shoot the nearest enemy, or drag it to aim. A shot through the middle is a headshot.\n"
            + "3. POWER is Thunder Strike. Ice puts up a wall, Frag throws a grenade, Medkit heals.\n"
            + "4. Team Rounds: buy first, then the first squad to win 4 rounds wins.\n"
            + "5. Island: stay inside the circle. Last squad standing wins.\n"
            + "6. Stand next to a knocked friend to revive.\n"
            + "7. If you are knocked you have 30 seconds. Tap REVIVE to get up alone, once each round.";

    static final String MODES = "\n\nModes\n"
            + "• Team Mode: players 1, 3, 5 are Team A and players 2, 4, 6 are Team B.\n"
            + "• Computer Mode: you play and computers fill the other places.\n"
            + "• 2 players: choose two players and pass the phone to each other.";

    static final String CHARADES = "Players: 2 to 10\n\n"
            + "1. The actor looks at the secret word alone.\n"
            + "2. Act it out without speaking, in 60 seconds.\n"
            + "3. If a player guesses it, the actor and the guesser get 1 point. In Team Mode the team gets 1 point.\n"
            + "4. The computer cannot watch acting, so in Computer Mode you guess emoji clues instead." + MODES;

    static final String TRUTHS = "Players: 2 to 10\n\n"
            + "1. Say two true things and one lie about yourself. You may type them.\n"
            + "2. Secretly choose which one is the lie.\n"
            + "3. The others guess the lie. A right guess gets 1 point. Each wrong guess gives you 1 point.\n"
            + "4. In Team Mode the other team makes one guess together." + MODES;

    static final String TOURNAMENT = "Players: 2 to 10\n\n"
            + "Round 1 is Dumb Charades and round 2 is Two Truths and a Lie. "
            + "Points add up and the highest total wins." + MODES;
}
