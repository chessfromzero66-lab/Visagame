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
            + "5. Players win by voting out the Spy. The Spy wins by guessing the place, or if the vote is wrong.";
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
}
