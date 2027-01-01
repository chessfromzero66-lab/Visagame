package com.my.sicachess;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** The questions of the four history games. Plain Java, so tests can check them. */
final class HistoryData {
    private HistoryData() { }

    /** {name, hard clue, middle clue, easy clue} */
    static final String[][] PEOPLE = {
            {"Ashoka", "I was the grandson of Chandragupta Maurya.", "The war of Kalinga changed my life.", "The wheel from my pillar is on India's flag."},
            {"Chandragupta Maurya", "Chanakya guided me.", "I defeated the Nanda rulers.", "I founded the Maurya Empire."},
            {"Akbar", "I became emperor at about 13.", "Birbal was in my court.", "I was the third Mughal emperor."},
            {"Babur", "I came from Central Asia.", "I won the first battle of Panipat.", "I founded the Mughal Empire."},
            {"Shah Jahan", "I built the Red Fort in Delhi.", "My wife was Mumtaz Mahal.", "I built the Taj Mahal."},
            {"Rajaraja Chola I", "My navy reached Sri Lanka.", "I was a great Chola king.", "I built the Big Temple at Thanjavur."},
            {"Rajendra Chola I", "My father was Rajaraja.", "My army marched to the Ganga.", "I built Gangaikonda Cholapuram."},
            {"Karikala Chola", "I ruled in the Sangam age.", "I won the battle of Venni.", "I built the Kallanai dam on the Kaveri."},
            {"Shivaji", "I used hill forts well.", "I was crowned at Raigad in 1674.", "I founded the Maratha kingdom."},
            {"Tipu Sultan", "I used rockets in war.", "I fought the British from Srirangapatna.", "I am called the Tiger of Mysore."},
            {"Rani Lakshmibai", "I fought in the revolt of 1857.", "I carried my son into battle.", "I was the queen of Jhansi."},
            {"Velu Nachiyar", "I fought the British before 1857.", "Kuyili was my brave commander.", "I was the queen of Sivagangai."},
            {"Veerapandiya Kattabomman", "I refused to pay tax to the British.", "I was hanged at Kayathar in 1799.", "I was the chieftain of Panchalankurichi."},
            {"Mahatma Gandhi", "I worked as a lawyer in South Africa.", "I led the Salt March.", "I am called the Father of the Nation."},
            {"Jawaharlal Nehru", "I wrote The Discovery of India.", "Children's Day is on my birthday.", "I was India's first Prime Minister."},
            {"B. R. Ambedkar", "I studied in America and England.", "I fought against untouchability.", "I led the drafting of the Constitution."},
            {"Sardar Patel", "I led the Bardoli struggle.", "I joined the princely states to India.", "I am called the Iron Man of India."},
            {"Subhas Chandra Bose", "I was president of the Congress in 1938.", "I led the Indian National Army.", "I am called Netaji."},
            {"Bhagat Singh", "I was born in Punjab in 1907.", "I threw a bomb in the Assembly in 1929.", "I was hanged in 1931 for the freedom struggle."},
            {"V. O. Chidambaram Pillai", "I was sent to prison by the British.", "I started an Indian shipping company.", "I am called Kappalottiya Thamizhan."},
            {"Subramania Bharati", "I edited the weekly India.", "I wrote songs for freedom and women's rights.", "I am the Tamil poet called Mahakavi."},
            {"K. Kamaraj", "I was called the King Maker.", "I started the school midday meal scheme widely.", "I was Chief Minister of Madras from 1954."},
            {"A. P. J. Abdul Kalam", "I was born in Rameswaram.", "I worked on rockets and missiles.", "I was the eleventh President of India."},
            {"Sarojini Naidu", "I was a poet.", "I was the first Indian woman to head the Congress.", "I am called the Nightingale of India."}};

    /** {year, event}. A negative year is BCE. */
    static final Object[][] EVENTS = {
            {-326, "Alexander fights Porus"}, {-261, "Ashoka's Kalinga war"}, {1010, "Thanjavur Big Temple is completed"},
            {1206, "The Delhi Sultanate begins"}, {1336, "The Vijayanagara Empire is founded"},
            {1498, "Vasco da Gama reaches India"}, {1526, "First battle of Panipat"}, {1600, "East India Company is formed"},
            {1639, "Madras is founded"}, {1757, "Battle of Plassey"}, {1799, "Tipu Sultan falls"},
            {1806, "Vellore mutiny"}, {1853, "First passenger train in India"}, {1857, "Great revolt against the British"},
            {1885, "Indian National Congress is formed"}, {1905, "Partition of Bengal"},
            {1919, "Jallianwala Bagh killings"}, {1920, "Non-Cooperation Movement"}, {1930, "Salt March"},
            {1942, "Quit India Movement"}, {1947, "India becomes independent"}, {1950, "The Constitution comes into force"},
            {1969, "ISRO is formed"}, {1975, "Aryabhata satellite is launched"}};

    /** {question, right answer, three wrong answers} */
    static final String[][] QUIZ = {
            {"Who founded the Maurya Empire?", "Chandragupta Maurya", "Ashoka", "Bindusara", "Harsha"},
            {"Which war made Ashoka turn to peace?", "Kalinga", "Panipat", "Plassey", "Buxar"},
            {"Who built the Thanjavur Big Temple?", "Rajaraja Chola I", "Karikala Chola", "Narasimhavarman", "Krishnadevaraya"},
            {"Who built the Kallanai dam?", "Karikala Chola", "Rajaraja Chola I", "Cheran Senguttuvan", "Pandya Nedunchezhiyan"},
            {"Which dynasty is famous for the Mamallapuram monuments?", "Pallava", "Chola", "Chera", "Gupta"},
            {"The Indus Valley city with the Great Bath is?", "Mohenjo-daro", "Harappa", "Lothal", "Kalibangan"},
            {"Who was the first Mughal emperor?", "Babur", "Humayun", "Akbar", "Aurangzeb"},
            {"Who built the Taj Mahal?", "Shah Jahan", "Akbar", "Jahangir", "Humayun"},
            {"In which year was the Battle of Plassey?", "1757", "1764", "1857", "1526"},
            {"The revolt of 1857 began at?", "Meerut", "Delhi", "Kanpur", "Jhansi"},
            {"Who was the queen of Sivagangai who fought the British?", "Velu Nachiyar", "Rani Lakshmibai", "Rani Mangammal", "Kuyili"},
            {"Where did the 1806 mutiny happen in Tamil Nadu?", "Vellore", "Madurai", "Tiruchi", "Salem"},
            {"The Salt March ended at?", "Dandi", "Vedaranyam", "Sabarmati", "Champaran"},
            {"Who led the salt march to Vedaranyam?", "C. Rajagopalachari", "K. Kamaraj", "Periyar", "V. O. Chidambaram Pillai"},
            {"When was the Quit India Movement launched?", "1942", "1920", "1930", "1947"},
            {"Who gave the slogan \"Jai Hind\" popular use with the INA?", "Subhas Chandra Bose", "Bhagat Singh", "Nehru", "Patel"},
            {"Who was the first President of India?", "Rajendra Prasad", "S. Radhakrishnan", "Nehru", "Ambedkar"},
            {"When did the Constitution come into force?", "26 January 1950", "15 August 1947", "26 November 1949", "2 October 1950"},
            {"Who founded the Vijayanagara Empire?", "Harihara and Bukka", "Krishnadevaraya", "Rama Raya", "Vijayalaya"},
            {"The Gupta period is often called?", "The Golden Age", "The Iron Age", "The Dark Age", "The Sangam Age"},
            {"Who wrote Arthashastra?", "Kautilya", "Kalidasa", "Megasthenes", "Banabhatta"},
            {"Who was the first woman Prime Minister of India?", "Indira Gandhi", "Sarojini Naidu", "Pratibha Patil", "Sucheta Kripalani"},
            {"Madras State was renamed Tamil Nadu in which year?", "1969", "1956", "1947", "1975"},
            {"Who came to India by sea in 1498?", "Vasco da Gama", "Columbus", "Magellan", "Marco Polo"}};

    /** {famous place, state} */
    static final String[][] PLACES = {
            {"Taj Mahal", "Uttar Pradesh"}, {"Meenakshi Amman Temple", "Tamil Nadu"}, {"Mamallapuram", "Tamil Nadu"},
            {"Hampi", "Karnataka"}, {"Mysore Palace", "Karnataka"}, {"Golden Temple", "Punjab"}, {"Hawa Mahal", "Rajasthan"},
            {"Chittorgarh Fort", "Rajasthan"}, {"Konark Sun Temple", "Odisha"}, {"Khajuraho temples", "Madhya Pradesh"},
            {"Sanchi Stupa", "Madhya Pradesh"}, {"Ajanta Caves", "Maharashtra"}, {"Gateway of India", "Maharashtra"},
            {"Mahabodhi Temple, Bodh Gaya", "Bihar"}, {"Nalanda ruins", "Bihar"}, {"Victoria Memorial", "West Bengal"},
            {"Charminar", "Telangana"}, {"Tirumala Temple", "Andhra Pradesh"}, {"Padmanabhaswamy Temple", "Kerala"},
            {"Rani ki Vav stepwell", "Gujarat"}, {"Sabarmati Ashram", "Gujarat"}, {"Kaziranga National Park", "Assam"},
            {"Kedarnath Temple", "Uttarakhand"}, {"Basilica of Bom Jesus", "Goa"}};

    /** Four events with different years, as indexes into EVENTS, in a mixed order. */
    static List<Integer> round(Random random) {
        List<Integer> all = new ArrayList<>();
        for (int i = 0; i < EVENTS.length; i++) all.add(i);
        Collections.shuffle(all, random);
        return new ArrayList<>(all.subList(0, 4));
    }

    static String year(int y) {
        return y < 0 ? -y + " BCE" : String.valueOf(y);
    }

    /** How many of the picked events are in their right place. */
    static int inPlace(List<Integer> picked) {
        List<Integer> sorted = new ArrayList<>(picked);
        sorted.sort((a, b) -> (Integer) EVENTS[a][0] - (Integer) EVENTS[b][0]);
        int right = 0;
        for (int i = 0; i < picked.size(); i++) if (picked.get(i).equals(sorted.get(i))) right++;
        return right;
    }

    /** The right answer and three others from the same column, mixed. */
    static List<String> choices(String[][] rows, int column, String right, Random random) {
        List<String> others = new ArrayList<>();
        for (String[] r : rows) if (!r[column].equals(right) && !others.contains(r[column])) others.add(r[column]);
        Collections.shuffle(others, random);
        List<String> out = new ArrayList<>(others.subList(0, 3));
        out.add(right);
        Collections.shuffle(out, random);
        return out;
    }
}
