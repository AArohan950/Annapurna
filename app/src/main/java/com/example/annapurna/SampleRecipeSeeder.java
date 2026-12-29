// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import java.util.ArrayList;
import java.util.List;

/**
 * Provides curated, authentic starter recipes so new users can explore scaling,
 * unit conversion, timers, meal planning, and grocery generation immediately.
 */
public final class SampleRecipeSeeder {

    private SampleRecipeSeeder() {
    }

    public static List<RecipeEntity> createStarterRecipes() {
        return createStarterRecipes(LanguageHelper.LANGUAGE_ENGLISH);
    }

    /** Starter recipes in Hindi when Hindi is the selected app language. */
    public static List<RecipeEntity> createStarterRecipes(boolean hindi) {
        return createStarterRecipes(hindi ? LanguageHelper.LANGUAGE_HINDI : LanguageHelper.LANGUAGE_ENGLISH);
    }

    /** Starter recipes in Hindi, Marathi, or English depending on {@code languageCode}. */
    public static List<RecipeEntity> createStarterRecipes(String languageCode) {
        List<RecipeEntity> starters = new ArrayList<>();

        RecipeEntity dalTadka = new RecipeEntity(
                "Grandma's Dal Tadka",
                "Dadi",
                "Main Course",
                ""
        );
        dalTadka.setDifficulty("Easy");
        dalTadka.setPrepTimeMinutes(10);
        dalTadka.setCookTimeMinutes(25);
        dalTadka.setServings(4);
        dalTadka.setOccasion("Everyday Comfort");
        dalTadka.setIngredients(
                "1 cup Toor Dal (split pigeon peas)\n"
                        + "3 cups Water\n"
                        + "1/2 tsp Turmeric powder\n"
                        + "2 tbsp Ghee\n"
                        + "1 tsp Cumin seeds\n"
                        + "4 cloves Garlic, finely chopped\n"
                        + "1 medium Onion, finely chopped\n"
                        + "2 medium Tomatoes, chopped\n"
                        + "1 tsp Kashmiri red chili powder\n"
                        + "1 pinch Hing (asafoetida)\n"
                        + "Salt to taste\n"
                        + "2 tbsp Fresh coriander leaves"
        );
        dalTadka.setInstructions(
                "1. Rinse 1 cup toor dal thoroughly and soak for 15 minutes.\n"
                        + "2. Pressure cook the dal with 3 cups water, turmeric, and salt for 3 whistles until soft.\n"
                        + "3. Whisk the cooked dal gently until creamy and keep warm on low heat.\n"
                        + "4. Heat 2 tbsp ghee in a small tadka pan and splutter cumin seeds and hing.\n"
                        + "5. Add chopped garlic and onions; saute until golden brown.\n"
                        + "6. Stir in tomatoes and red chili powder, cooking until the ghee separates.\n"
                        + "7. Pour the sizzling tadka over the dal, garnish with coriander, and serve hot with steamed rice."
        );
        dalTadka.setSecretTip("Finish with a tiny pinch of kasuri methi crushed between your palms right before serving.");
        dalTadka.setCookingNotes("Add 1/2 cup warm water if the dal thickens after standing.");
        dalTadka.setCalories("280");
        dalTadka.setProtein("14");
        dalTadka.setCarbs("42");
        dalTadka.setFats("7");
        starters.add(dalTadka);

        RecipeEntity masalaChai = new RecipeEntity(
                "Kadak Masala Chai",
                "Mom",
                "Beverages",
                ""
        );
        masalaChai.setDifficulty("Easy");
        masalaChai.setPrepTimeMinutes(5);
        masalaChai.setCookTimeMinutes(10);
        masalaChai.setServings(2);
        masalaChai.setOccasion("Morning & Rainy Evenings");
        masalaChai.setIngredients(
                "1 cup Water\n"
                        + "1 cup Whole Milk\n"
                        + "2 tsp Assam loose black tea leaves\n"
                        + "2 tsp Sugar (or to taste)\n"
                        + "1 inch Fresh ginger, crushed\n"
                        + "2 Green cardamom pods, lightly crushed\n"
                        + "1 small Cinnamon stick"
        );
        masalaChai.setInstructions(
                "1. Bring 1 cup water to a rolling boil with crushed ginger, cardamom, and cinnamon.\n"
                        + "2. Simmer the spiced water for 2 minutes so the aromatics infuse cleanly.\n"
                        + "3. Add tea leaves and sugar, boiling for another 2 minutes until deep amber.\n"
                        + "4. Pour in 1 cup milk and bring to a gentle rise twice while whisking with a ladle.\n"
                        + "5. Strain through a fine sieve into warm cups and serve immediately."
        );
        masalaChai.setSecretTip("Always crush fresh ginger and cardamom just before boiling instead of using pre-ground powder.");
        masalaChai.setCookingNotes("Reduce sugar by half if pairing with sweet biscuits or besan ladoo.");
        masalaChai.setCalories("110");
        masalaChai.setProtein("3");
        masalaChai.setCarbs("14");
        masalaChai.setFats("4");
        starters.add(masalaChai);

        RecipeEntity kandaPoha = new RecipeEntity(
                "Kanda Batata Poha",
                "Shashank",
                "Breakfast",
                ""
        );
        kandaPoha.setDifficulty("Easy");
        kandaPoha.setPrepTimeMinutes(10);
        kandaPoha.setCookTimeMinutes(12);
        kandaPoha.setServings(2);
        kandaPoha.setOccasion("Quick Weekday Breakfast");
        kandaPoha.setIngredients(
                "2 cups Thick Poha (flattened rice)\n"
                        + "1.5 tbsp Cooking Oil\n"
                        + "1/2 tsp Mustard seeds\n"
                        + "1/4 cup Raw peanuts\n"
                        + "1 medium Onion, finely chopped\n"
                        + "1 small Potato, finely diced\n"
                        + "8 Curry leaves\n"
                        + "1/2 tsp Turmeric powder\n"
                        + "1 tsp Sugar\n"
                        + "1 tbsp Lemon juice\n"
                        + "Salt to taste\n"
                        + "2 tbsp Fresh coriander leaves"
        );
        kandaPoha.setInstructions(
                "1. Rinse poha in a colander under running water for 15 seconds and drain completely.\n"
                        + "2. Toss the damp poha gently with turmeric, salt, and sugar; set aside for 5 minutes.\n"
                        + "3. Heat oil in a kadhai, roast peanuts until crisp, and set them aside.\n"
                        + "4. Temper mustard seeds and curry leaves, then saute diced potatoes until tender.\n"
                        + "5. Add onions and cook until translucent without browning.\n"
                        + "6. Fold in the seasoned poha, cover for 2 minutes on low steam, finish with lemon juice, peanuts, and coriander."
        );
        kandaPoha.setSecretTip("Never soak thick poha in a bowl; a quick rinse in a sieve keeps every flake fluffy and separate.");
        kandaPoha.setCookingNotes("Top with crunchy sev right before serving for authentic street-style texture.");
        kandaPoha.setCalories("260");
        kandaPoha.setProtein("6");
        kandaPoha.setCarbs("44");
        kandaPoha.setFats("7");
        starters.add(kandaPoha);

        RecipeEntity besanLadoo = new RecipeEntity(
                "Festive Besan Ladoo",
                "Nani",
                "Sweets",
                ""
        );
        besanLadoo.setDifficulty("Medium");
        besanLadoo.setPrepTimeMinutes(10);
        besanLadoo.setCookTimeMinutes(30);
        besanLadoo.setServings(6);
        besanLadoo.setOccasion("Diwali & Celebrations");
        besanLadoo.setIngredients(
                "2 cups Coarse Besan (gram flour)\n"
                        + "1/2 cup Pure Ghee\n"
                        + "1 cup Powdered sugar (or boora)\n"
                        + "1/2 tsp Cardamom powder\n"
                        + "2 tbsp Chopped almonds and cashews"
        );
        besanLadoo.setInstructions(
                "1. Heat ghee in a heavy-bottomed kadhai over low flame and add coarse besan.\n"
                        + "2. Roast slowly for 20 to 25 minutes, stirring continuously so it turns golden and nutty without scorching.\n"
                        + "3. Sprinkle 1 tbsp water on the hot mixture for traditional grainy texture, then turn off heat.\n"
                        + "4. Transfer to a wide bowl and cool until just warm to the touch.\n"
                        + "5. Mix in powdered sugar, cardamom powder, and roasted nuts thoroughly.\n"
                        + "6. Shape into smooth, firm ladoos while slightly warm."
        );
        besanLadoo.setSecretTip("Wait until the roasted besan cools to lukewarm before adding sugar; hot besan melts sugar into a sticky paste.");
        besanLadoo.setCookingNotes("Stores well in an airtight steel container for up to 3 weeks.");
        besanLadoo.setCalories("195");
        besanLadoo.setProtein("4");
        besanLadoo.setCarbs("22");
        besanLadoo.setFats("10");
        starters.add(besanLadoo);

        RecipeEntity masalaOmelette = new RecipeEntity(
                "Classic Masala Omelette",
                "Mom",
                "Breakfast",
                ""
        );
        masalaOmelette.setDifficulty("Easy");
        masalaOmelette.setPrepTimeMinutes(5);
        masalaOmelette.setCookTimeMinutes(5);
        masalaOmelette.setServings(1);
        masalaOmelette.setOccasion("Quick High Protein Breakfast");
        masalaOmelette.setIngredients(
                "2 large Eggs\n"
                        + "1 small Onion, finely chopped\n"
                        + "1 small Tomato, finely chopped\n"
                        + "1 Green chili, finely chopped\n"
                        + "2 tbsp Fresh coriander leaves\n"
                        + "1/4 tsp Turmeric powder\n"
                        + "1/4 tsp Red chili powder\n"
                        + "1 tbsp Oil or butter\n"
                        + "Salt to taste"
        );
        masalaOmelette.setInstructions(
                "1. Crack eggs into a bowl with salt, turmeric, and red chili powder, then whisk until frothy.\n"
                        + "2. Fold in chopped onion, tomato, green chili, and coriander.\n"
                        + "3. Heat 1 tbsp oil or butter in a non-stick pan over medium heat.\n"
                        + "4. Pour in the egg mixture and swirl gently to spread evenly.\n"
                        + "5. Cook for 2 minutes until the edges set, flip carefully, and cook 1 more minute.\n"
                        + "6. Serve hot with toasted bread or paratha."
        );
        masalaOmelette.setSecretTip("Add 1 tbsp milk while whisking eggs for an extra soft, fluffy texture.");
        masalaOmelette.setCookingNotes("Swap green chili for black pepper for a milder breakfast.");
        masalaOmelette.setCalories("235");
        masalaOmelette.setProtein("14");
        masalaOmelette.setCarbs("6");
        masalaOmelette.setFats("17");
        masalaOmelette.setFiber("1");
        masalaOmelette.setSodium("310");
        starters.add(masalaOmelette);

        RecipeEntity spinachOmelette = new RecipeEntity(
                "Spinach Cheese Omelette",
                "Shashank",
                "Breakfast",
                ""
        );
        spinachOmelette.setDifficulty("Easy");
        spinachOmelette.setPrepTimeMinutes(5);
        spinachOmelette.setCookTimeMinutes(6);
        spinachOmelette.setServings(1);
        spinachOmelette.setOccasion("Post Workout & Weekday Morning");
        spinachOmelette.setIngredients(
                "2 large Eggs\n"
                        + "1 cup Fresh spinach, chopped\n"
                        + "2 tbsp Grated cheese\n"
                        + "1 tbsp Milk\n"
                        + "1 tsp Butter\n"
                        + "1/4 tsp Black pepper\n"
                        + "Salt to taste"
        );
        spinachOmelette.setInstructions(
                "1. Whisk eggs with milk, salt, and black pepper until smooth.\n"
                        + "2. Melt butter in a pan on medium low heat and wilt spinach for 1 minute.\n"
                        + "3. Pour the whisked eggs evenly over the spinach.\n"
                        + "4. When mostly set, sprinkle grated cheese across one half.\n"
                        + "5. Fold the omelette gently, cook 30 seconds until cheese melts, and serve warm."
        );
        spinachOmelette.setSecretTip("Keep the flame low so the eggs stay tender while the cheese melts.");
        spinachOmelette.setCookingNotes("Add 1/4 tsp garlic powder or chili flakes for extra warmth.");
        spinachOmelette.setCalories("295");
        spinachOmelette.setProtein("19");
        spinachOmelette.setCarbs("4");
        spinachOmelette.setFats("22");
        spinachOmelette.setFiber("1");
        spinachOmelette.setSodium("380");
        starters.add(spinachOmelette);

        RecipeEntity alooParatha = new RecipeEntity(
                "Aloo Paratha",
                "Dadi",
                "Breakfast",
                ""
        );
        alooParatha.setDifficulty("Medium");
        alooParatha.setPrepTimeMinutes(20);
        alooParatha.setCookTimeMinutes(15);
        alooParatha.setServings(2);
        alooParatha.setOccasion("Sunday Brunch & Tiffin");
        alooParatha.setIngredients(
                "2 cups Whole wheat flour (atta)\n"
                        + "3 medium Potatoes, boiled and mashed\n"
                        + "1 small Onion, finely chopped\n"
                        + "1 Green chili, finely chopped\n"
                        + "1/2 tsp Cumin powder\n"
                        + "1/2 tsp Garam masala\n"
                        + "2 tbsp Fresh coriander leaves\n"
                        + "2 tbsp Ghee for roasting\n"
                        + "Salt to taste"
        );
        alooParatha.setInstructions(
                "1. Knead whole wheat flour with a pinch of salt and warm water into a soft dough; rest 15 minutes.\n"
                        + "2. Mix mashed potatoes with onion, green chili, cumin powder, garam masala, coriander, and salt.\n"
                        + "3. Divide dough and stuffing into equal portions.\n"
                        + "4. Flatten a dough ball, place stuffing in the center, seal the edges, and roll gently into a flatbread.\n"
                        + "5. Roast on a hot tawa until light golden spots appear, brush with ghee, and flip until crisp.\n"
                        + "6. Serve hot with curd and mango pickle."
        );
        alooParatha.setSecretTip("Cool boiled potatoes completely before mashing so the stuffing stays dry and never tears the dough.");
        alooParatha.setCookingNotes("Pairs well with plain dahi or homemade white butter.");
        alooParatha.setCalories("310");
        alooParatha.setProtein("8");
        alooParatha.setCarbs("48");
        alooParatha.setFats("10");
        alooParatha.setFiber("6");
        alooParatha.setSodium("290");
        starters.add(alooParatha);

        RecipeEntity paneerParatha = new RecipeEntity(
                "Palak Paneer Paratha",
                "Mom",
                "Main Course",
                ""
        );
        paneerParatha.setDifficulty("Medium");
        paneerParatha.setPrepTimeMinutes(20);
        paneerParatha.setCookTimeMinutes(15);
        paneerParatha.setServings(2);
        paneerParatha.setOccasion("Lunchbox & Wholesome Dinner");
        paneerParatha.setIngredients(
                "2 cups Whole wheat flour (atta)\n"
                        + "1 cup Fresh spinach puree\n"
                        + "150g Paneer, grated\n"
                        + "1/2 tsp Ajwain (carom seeds)\n"
                        + "1/2 tsp Ginger paste\n"
                        + "1/2 tsp Chaat masala\n"
                        + "2 tbsp Fresh coriander leaves\n"
                        + "2 tsp Ghee for roasting\n"
                        + "Salt to taste"
        );
        paneerParatha.setInstructions(
                "1. Knead whole wheat flour with spinach puree, ajwain, and salt into a smooth green dough.\n"
                        + "2. Combine grated paneer with ginger paste, chaat masala, coriander, and salt.\n"
                        + "3. Roll a small disc of dough, place paneer filling inside, seal carefully, and roll flat.\n"
                        + "4. Cook on a medium hot tawa with light ghee until golden on both sides.\n"
                        + "5. Serve warm with mint chutney or curd."
        );
        paneerParatha.setSecretTip("Squeeze excess moisture from grated paneer in a clean cloth so rolling is effortless.");
        paneerParatha.setCookingNotes("Pack wrapped in parchment paper to stay soft in tiffin boxes.");
        paneerParatha.setCalories("345");
        paneerParatha.setProtein("16");
        paneerParatha.setCarbs("42");
        paneerParatha.setFats("13");
        paneerParatha.setFiber("7");
        paneerParatha.setSodium("320");
        starters.add(paneerParatha);

        if (LanguageHelper.LANGUAGE_HINDI.equals(languageCode)) {
            applyHindi(starters);
        } else if (LanguageHelper.LANGUAGE_MARATHI.equals(languageCode)) {
            applyMarathi(starters);
        } else if (LanguageHelper.LANGUAGE_GUJARATI.equals(languageCode)) {
            applyGujarati(starters);
        } else if (LanguageHelper.LANGUAGE_TAMIL.equals(languageCode)) {
            applyTamil(starters);
        } else if (LanguageHelper.LANGUAGE_BENGALI.equals(languageCode)) {
            applyBengali(starters);
        }
        return starters;
    }

    private static void applyHindi(List<RecipeEntity> starters) {
        RecipeEntity dal = starters.get(0);
        dal.setName("दादी की दाल तड़का");
        dal.setChef("दादी");
        dal.setOccasion("रोज़ का आरामदायक खाना");
        dal.setIngredients("1 कप तूर दाल\n3 कप पानी\n1/2 छोटा चम्मच हल्दी पाउडर\n2 बड़े चम्मच घी\n1 छोटा चम्मच जीरा\n4 लहसुन की कलियाँ, बारीक कटी हुई\n1 मध्यम प्याज़, बारीक कटा हुआ\n2 मध्यम टमाटर, कटे हुए\n1 छोटा चम्मच कश्मीरी लाल मिर्च पाउडर\n1 चुटकी हींग\nस्वादानुसार नमक\n2 बड़े चम्मच ताज़ा हरा धनिया");
        dal.setInstructions("1. 1 कप तूर दाल अच्छी तरह धोकर 15 मिनट भिगोएँ।\n2. दाल को 3 कप पानी, हल्दी और नमक के साथ 3 सीटी तक प्रेशर कुक करें।\n3. पकी दाल को हल्के से फेंटकर मलाईदार बनाएँ और धीमी आँच पर गर्म रखें।\n4. छोटे तड़का पैन में 2 बड़े चम्मच घी गर्म करके जीरा और हींग चटकाएँ।\n5. कटा लहसुन और प्याज़ डालकर सुनहरा भूनें।\n6. टमाटर और लाल मिर्च पाउडर मिलाकर घी अलग होने तक पकाएँ।\n7. गरम तड़का दाल पर डालें, हरा धनिया सजाएँ और उबले चावल के साथ गरम परोसें।");
        dal.setSecretTip("परोसने से ठीक पहले हथेलियों के बीच मसलकर एक चुटकी कसूरी मेथी डालें।");
        dal.setCookingNotes("दाल गाढ़ी हो जाए तो 1/2 कप गर्म पानी मिलाएँ।");

        RecipeEntity chai = starters.get(1);
        chai.setName("कड़क मसाला चाय");
        chai.setChef("माँ");
        chai.setOccasion("सुबह और बारिश की शाम");
        chai.setIngredients("1 कप पानी\n1 कप फुल क्रीम दूध\n2 छोटे चम्मच असम की खुली काली चाय पत्ती\n2 छोटे चम्मच चीनी (या स्वादानुसार)\n1 इंच ताज़ा अदरक, कुचला हुआ\n2 हरी इलायची, हल्की कुचली हुई\n1 छोटा दालचीनी का टुकड़ा");
        chai.setInstructions("1. कुचले अदरक, इलायची और दालचीनी के साथ 1 कप पानी उबालें।\n2. मसालेदार पानी को 2 मिनट धीमी आँच पर पकाएँ।\n3. चाय पत्ती और चीनी डालकर गहरा रंग आने तक 2 मिनट और उबालें।\n4. 1 कप दूध डालकर दो बार हल्का उबाल आने दें।\n5. छलनी से छानकर गर्म कपों में तुरंत परोसें।");
        chai.setSecretTip("पिसे मसाले की जगह उबालने से ठीक पहले ताज़ा अदरक और इलायची कूटें।");
        chai.setCookingNotes("नमकीन बिस्कुट या बेसन लड्डू के साथ चीनी आधी कर दें।");

        RecipeEntity poha = starters.get(2);
        poha.setName("कांदा बटाटा पोहा");
        poha.setOccasion("झटपट सप्ताह के दिन का नाश्ता");
        poha.setIngredients("2 कप मोटा पोहा (चिवड़ा)\n1.5 बड़े चम्मच तेल\n1/2 छोटा चम्मच राई\n1/4 कप कच्ची मूंगफली\n1 मध्यम प्याज़, बारीक कटा हुआ\n1 छोटा आलू, बारीक कटा हुआ\n8 करी पत्ते\n1/2 छोटा चम्मच हल्दी पाउडर\n1 छोटा चम्मच चीनी\n1 बड़ा चम्मच नींबू का रस\nस्वादानुसार नमक\n2 बड़े चम्मच ताज़ा हरा धनिया");
        poha.setInstructions("1. पोहा छलनी में 15 सेकंड बहते पानी के नीचे धोकर पूरी तरह निथारें।\n2. नम पोहे में हल्दी, नमक और चीनी हल्के से मिलाकर 5 मिनट रखें।\n3. कड़ाही में तेल गर्म करके मूंगफली कुरकुरी भूनकर अलग रखें।\n4. राई और करी पत्ता तड़काकर आलू नरम होने तक भूनें।\n5. प्याज़ डालकर बिना भूरा किए पारदर्शी होने तक पकाएँ।\n6. मसालेदार पोहा मिलाएँ, धीमी भाप पर 2 मिनट ढकें, नींबू रस, मूंगफली और हरा धनिया डालकर परोसें।");
        poha.setSecretTip("मोटा पोहा कटोरे में कभी न भिगोएँ; छलनी में झटपट धोने से हर दाना खिला रहता है।");
        poha.setCookingNotes("परोसने से ठीक पहले ऊपर से कुरकुरी सेव डालें।");

        RecipeEntity ladoo = starters.get(3);
        ladoo.setName("त्योहार वाले बेसन लड्डू");
        ladoo.setChef("नानी");
        ladoo.setOccasion("दीवाली और उत्सव");
        ladoo.setIngredients("2 कप दरदरा बेसन\n1/2 कप शुद्ध घी\n1 कप पिसी चीनी (या बूरा)\n1/2 छोटा चम्मच इलायची पाउडर\n2 बड़े चम्मच कटे बादाम और काजू");
        ladoo.setInstructions("1. भारी तले की कड़ाही में धीमी आँच पर घी गर्म करके दरदरा बेसन डालें।\n2. 20 से 25 मिनट लगातार चलाते हुए धीरे भूनें, जब तक सुनहरा और सुगंधित न हो जाए।\n3. पारंपरिक दानेदार बनावट के लिए गर्म मिश्रण पर 1 बड़ा चम्मच पानी छिड़ककर आँच बंद करें।\n4. चौड़े कटोरे में निकालकर हल्का गर्म रहने तक ठंडा करें।\n5. पिसी चीनी, इलायची पाउडर और भुने मेवे अच्छी तरह मिलाएँ।\n6. हल्का गर्म रहते हुए चिकने, कड़े लड्डू बनाएँ।");
        ladoo.setSecretTip("चीनी डालने से पहले भुना बेसन गुनगुना ठंडा करें; गर्म बेसन चीनी पिघलाकर चिपचिपा कर देता है।");
        ladoo.setCookingNotes("हवाबंद स्टील डिब्बे में 3 सप्ताह तक ठीक रहते हैं।");

        RecipeEntity masalaOmelette = starters.get(4);
        masalaOmelette.setName("क्लासिक मसाला ऑमलेट");
        masalaOmelette.setChef("माँ");
        masalaOmelette.setOccasion("झटपट प्रोटीन नाश्ता");
        masalaOmelette.setIngredients("2 बड़े अंडे\n1 छोटा प्याज़, बारीक कटा हुआ\n1 छोटा टमाटर, बारीक कटा हुआ\n1 हरी मिर्च, बारीक कटी हुई\n2 बड़े चम्मच हरा धनिया\n1/4 छोटा चम्मच हल्दी\n1/4 छोटा चम्मच लाल मिर्च\n1 बड़ा चम्मच तेल या मक्खन\nस्वादानुसार नमक");
        masalaOmelette.setInstructions("1. अंडों को नमक, हल्दी और लाल मिर्च के साथ झागदार होने तक फेंटें।\n2. प्याज़, टमाटर, हरी मिर्च और धनिया मिलाएँ।\n3. पैन में तेल या मक्खन गर्म कर मिश्रण फैलाएँ।\n4. 2 मिनट पकाएँ, पलटकर 1 मिनट और सेकें और गरम परोसें।");
        masalaOmelette.setSecretTip("अंडे फेंटते समय 1 बड़ा चम्मच दूध मिलाएँ ताकि ऑमलेट नरम बने।");
        masalaOmelette.setCookingNotes("कम तीखे नाश्ते के लिए हरी मिर्च की जगह काली मिर्च डालें।");

        RecipeEntity spinachOmelette = starters.get(5);
        spinachOmelette.setName("पालक चीज़ ऑमलेट");
        spinachOmelette.setOccasion("वर्कआउट के बाद का नाश्ता");
        spinachOmelette.setIngredients("2 बड़े अंडे\n1 कप कटा पालक\n2 बड़े चम्मच कद्दूकस चीज़\n1 बड़ा चम्मच दूध\n1 छोटा चम्मच मक्खन\n1/4 छोटा चम्मच काली मिर्च\nस्वादानुसार नमक");
        spinachOmelette.setInstructions("1. अंडे, दूध, नमक और काली मिर्च को अच्छी तरह फेंटें।\n2. धीमी आँच पर मक्खन पिघलाकर पालक 1 मिनट पकाएँ।\n3. फेंटे अंडे ऊपर फैलाएँ और आधी तरफ चीज़ छिड़कें।\n4. मोड़कर चीज़ पिघलने तक पकाएँ और गरमागरम परोसें।");
        spinachOmelette.setSecretTip("आँच धीमी रखें ताकि अंडे मुलायम रहें।");
        spinachOmelette.setCookingNotes("स्वाद बढ़ाने के लिए चुटकी भर चिली फ्लेक्स डालें।");

        RecipeEntity alooParatha = starters.get(6);
        alooParatha.setName("आलू पराठा");
        alooParatha.setChef("दादी");
        alooParatha.setOccasion("रविवार का नाश्ता और टिफिन");
        alooParatha.setIngredients("2 कप गेहूं का आटा\n3 मध्यम उबले और मसले आलू\n1 छोटा प्याज़, बारीक कटा\n1 हरी मिर्च, बारीक कटी\n1/2 छोटा चम्मच जीरा पाउडर\n1/2 छोटा चम्मच गरम मसाला\n2 बड़े चम्मच हरा धनिया\n2 बड़े चम्मच घी\nस्वादानुसार नमक");
        alooParatha.setInstructions("1. गेहूं के आटे से नरम आटा गूंथकर 15 मिनट ढकें।\n2. आलू में प्याज़, मिर्च, मसाले, धनिया और नमक मिलाएँ।\n3. आटे की लोई में भरावन रखकर बंद करें और हल्के हाथ से बेलें।\n4. गर्म तवे पर घी लगाकर दोनों तरफ सुनहरा सेकें और दही के साथ परोसें।");
        alooParatha.setSecretTip("उबले आलू पूरी तरह ठंडे होने पर मसलें ताकि पराठा फटे नहीं।");
        alooParatha.setCookingNotes("दही या सफेद मक्खन के साथ स्वादिष्ट लगता है।");

        RecipeEntity paneerParatha = starters.get(7);
        paneerParatha.setName("पालक पनीर पराठा");
        paneerParatha.setChef("माँ");
        paneerParatha.setOccasion("टिफिन और रात का खाना");
        paneerParatha.setIngredients("2 कप गेहूं का आटा\n1 कप पालक प्यूरी\n150 ग्राम कद्दूकस पनीर\n1/2 छोटा चम्मच अजवाइन\n1/2 छोटा चम्मच अदरक पेस्ट\n1/2 छोटा चम्मच चाट मसाला\n2 बड़े चम्मच हरा धनिया\n2 छोटे चम्मच घी\nस्वादानुसार नमक");
        paneerParatha.setInstructions("1. पालक प्यूरी, अजवाइन और नमक के साथ नरम आटा गूंथें।\n2. पनीर में अदरक पेस्ट, चाट मसाला, धनिया और नमक मिलाएँ।\n3. लोई में भरावन भरकर हल्के से बेलें।\n4. तवे पर हल्के घी से दोनों ओर सुनहरा सेकें और चटनी के साथ परोसें।");
        paneerParatha.setSecretTip("पनीर का अतिरिक्त पानी कपड़े से निचोड़ लें ताकि बेलना आसान रहे।");
        paneerParatha.setCookingNotes("टिफिन में नरम रखने के लिए बटर पेपर में लपेटें।");
    }

    private static void applyMarathi(List<RecipeEntity> starters) {
        RecipeEntity dal = starters.get(0);
        dal.setName("आजीची फोडणीची डाळ");
        dal.setChef("आजी");
        dal.setOccasion("दररोजचे साधे जेवण");
        dal.setIngredients("1 कप तूर डाळ\n3 कप पाणी\n1/2 चमचा हळद\n2 मोठे चमचे तूप\n1 चमचा जिरे\n4 लसूण पाकळ्या, बारीक चिरलेल्या\n1 मध्यम कांदा, बारीक चिरलेला\n2 मध्यम टोमॅटो, चिरलेले\n1 चमचा काश्मिरी लाल तिखट\n1 चिमूट हिंग\nचवीनुसार मीठ\n2 मोठे चमचे ताजी कोथिंबीर");
        dal.setInstructions("1. 1 कप तूर डाळ स्वच्छ धुऊन 15 मिनिटे भिजवा.\n2. डाळीत 3 कप पाणी, हळद आणि मीठ घालून कुकरमध्ये 3 शिट्ट्या घ्या.\n3. शिजलेली डाळ हलकी घोटून मंद आचेवर गरम ठेवा.\n4. छोट्या कढईत 2 मोठे चमचे तूप गरम करून जिरे आणि हिंगाची फोडणी द्या.\n5. चिरलेला लसूण आणि कांदा सोनेरी रंगावर परतून घ्या.\n6. टोमॅटो आणि लाल तिखट घालून तूप सुटेपर्यंत शिजवा.\n7. गरम फोडणी डाळीवर ओता, कोथिंबीर घाला आणि वाफाळलेल्या भातासोबत सर्व्ह करा.");
        dal.setSecretTip("वाढण्यापूर्वी अगदी शेवटी हातावर चोळून चिमूटभर कसुरी मेथी घाला.");
        dal.setCookingNotes("डाळ घट्ट झाल्यास 1/2 कप कोमट पाणी घाला.");

        RecipeEntity chai = starters.get(1);
        chai.setName("कडक मसाला चहा");
        chai.setChef("आई");
        chai.setOccasion("सकाळ आणि पावसाळी संध्याकाळ");
        chai.setIngredients("1 कप पाणी\n1 कप दूध\n2 चमचे आसाम चहा पावडर\n2 चमचे साखर\n1 इंच ताजे आले, ठेचलेले\n2 हिरव्या वेलची, ठेचलेल्या\n1 छोटा तुकडा दालचिनी");
        chai.setInstructions("1. 1 कप पाण्यात ठेचलेले आले, वेलची आणि दालचिनी घालून उकळवा.\n2. मसाल्यांचा सुगंध येण्यासाठी 2 मिनिटे मंद आचेवर उकळू द्या.\n3. चहा पावडर आणि साखर घालून गडद रंग येईपर्यंत 2 मिनिटे उकळा.\n4. 1 कप दूध घालून पळीने ढवळत दोन वेळा उकळी आणा.\n5. बारीक गाळणीने गाळून गरमागरम कपांत लगेच सर्व्ह करा.");
        chai.setSecretTip("पूड वापरण्याऐवजी उकळण्यापूर्वी ताजे आले आणि वेलची ठेचून घाला.");
        chai.setCookingNotes("खारी किंवा बेसन लाडू सोबत घेतल्यास साखर अर्धी ठेवा.");

        RecipeEntity poha = starters.get(2);
        poha.setName("कांदा बटाटा पोहे");
        poha.setOccasion("झटपट सकाळचा नाश्ता");
        poha.setIngredients("2 कप जाड पोहे\n1.5 मोठे चमचे तेल\n1/2 चमचा मोहरी\n1/4 कप कच्चे शेंगदाणे\n1 मध्यम कांदा, बारीक चिरलेला\n1 छोटा बटाटा, बारीक चिरलेला\n8 कढीपत्त्याची पाने\n1/2 चमचा हळद\n1 चमचा साखर\n1 मोठा चमचा लिंबाचा रस\nचवीनुसार मीठ\n2 मोठे चमचे कोथिंबीर");
        poha.setInstructions("1. चाळणीत पोहे 15 सेकंद पाण्याखाली धुऊन पूर्ण निथळून घ्या.\n2. ओल्या पोह्यांमध्ये हळद, मीठ आणि साखर हलकेच मिसळून 5 मिनिटे ठेवा.\n3. कढईत तेल गरम करून शेंगदाणे कुरकुरीत तळून बाजूला काढा.\n4. मोहरी आणि कढीपत्त्याची फोडणी देऊन बटाटा मऊ होईपर्यंत परता.\n5. कांदा घालून तपकिरी न करता पारदर्शक होईपर्यंत शिजवा.\n6. पोहे मिसळा, झाकण ठेवून 2 मिनिटे वाफ आणा, लिंबू रस, शेंगदाणे आणि कोथिंबीर घालून सर्व्ह करा.");
        poha.setSecretTip("जाड पोहे भांड्यात कधीही भिजवू नका; चाळणीत पटकन धुतल्याने दाणा न दाणा सुटा राहतो.");
        poha.setCookingNotes("सर्व्ह करण्यापूर्वी वरून कुरकुरीत शेव घाला.");

        RecipeEntity ladoo = starters.get(3);
        ladoo.setName("सणासुदीचे बेसन लाडू");
        ladoo.setChef("आजी");
        ladoo.setOccasion("दिवाळी आणि सण");
        ladoo.setIngredients("2 कप रवाळ बेसन\n1/2 कप शुद्ध तूप\n1 कप पिठीसाखर\n1/2 चमचा वेलची पूड\n2 मोठे चमचे चिरलेले बदाम आणि काजू");
        ladoo.setInstructions("1. जाड बुडाच्या कढईत मंद आचेवर तूप गरम करून बेसन घाला.\n2. 20 ते 25 मिनिटे सतत ढवळत खमंग आणि सोनेरी होईपर्यंत भाजा.\n3. दाणेदार चवीसाठी गरम मिश्रणावर 1 मोठा चमचा पाण्याचा हबका मारून गॅस बंद करा.\n4. मोठ्या ताटात काढून कोमट होईपर्यंत थंड करा.\n5. पिठीसाखर, वेलची पूड आणि तळलेला सुकामेवा नीट मिसळा.\n6. मिश्रण कोमट असतानाच गोल व घट्ट लाडू वळा.");
        ladoo.setSecretTip("साखर घालण्यापूर्वी भाजलेले बेसन कोमट होऊ द्या; गरम बेसनात साखर विरघळून मिश्रण चिकट होते.");
        ladoo.setCookingNotes("हवाबंद स्टीलच्या डब्यात 3 आठवडे चांगले टिकतात.");

        RecipeEntity masalaOmelette = starters.get(4);
        masalaOmelette.setName("क्लासिक मसाला ऑम्लेट");
        masalaOmelette.setChef("आई");
        masalaOmelette.setOccasion("झटपट प्रोटीन नाश्ता");
        masalaOmelette.setIngredients("2 मोठी अंडी\n1 छोटा कांदा, बारीक चिरलेला\n1 छोटा टोमॅटो, बारीक चिरलेला\n1 हिरवी मिरची, बारीक चिरलेली\n2 मोठे चमचे कोथिंबीर\n1/4 चमचा हळद\n1/4 चमचा लाल तिखट\n1 मोठा चमचा तेल किंवा बटर\nचवीनुसार मीठ");
        masalaOmelette.setInstructions("1. अंडी, मीठ, हळद आणि तिखट एकत्र करून फेस येईपर्यंत फेटून घ्या.\n2. कांदा, टोमॅटो, मिरची आणि कोथिंबीर मिसळा.\n3. पॅनमध्ये तेल किंवा बटर गरम करून मिश्रण ओता.\n4. दोन्ही बाजूंनी सोनेरी भाजून गरमागरम सर्व्ह करा.");
        masalaOmelette.setSecretTip("ऑम्लेट मऊ होण्यासाठी फेटताना 1 मोठा चमचा दूध घाला.");
        masalaOmelette.setCookingNotes("कमी तिखटासाठी मिरचीऐवजी काळी मिरी वापरा.");

        RecipeEntity spinachOmelette = starters.get(5);
        spinachOmelette.setName("पालक चीज ऑम्लेट");
        spinachOmelette.setOccasion("व्यायामानंतरचा नाश्ता");
        spinachOmelette.setIngredients("2 मोठी अंडी\n1 कप चिरलेला पालक\n2 मोठे चमचे किसलेले चीज\n1 मोठा चमचा दूध\n1 चमचा बटर\n1/4 चमचा काळी मिरी\nचवीनुसार मीठ");
        spinachOmelette.setInstructions("1. अंडी, दूध, मीठ आणि काळी मिरी एकत्र फेटून घ्या.\n2. मंद आचेवर बटरमध्ये पालक 1 मिनिट परतून घ्या.\n3. वरून फेटलेली अंडी ओतून एका बाजूला चीज घाला.\n4. दुमडून चीज वितळेपर्यंत शिजवा आणि गरम सर्व्ह करा.");
        spinachOmelette.setSecretTip("आच मंद ठेवल्यास अंडी मऊ राहतात.");
        spinachOmelette.setCookingNotes("अधिक चवीसाठी चिमूटभर चिली फ्लेक्स घाला.");

        RecipeEntity alooParatha = starters.get(6);
        alooParatha.setName("बटाटा पराठा");
        alooParatha.setChef("आजी");
        alooParatha.setOccasion("रविवारचा नाश्ता आणि डबा");
        alooParatha.setIngredients("2 कप गव्हाचे पीठ\n3 मध्यम उकडलेले बटाटे\n1 छोटा कांदा, बारीक चिरलेला\n1 हिरवी मिरची\n1/2 चमचा जिरे पूड\n1/2 चमचा गरम मसाला\n2 मोठे चमचे कोथिंबीर\n2 मोठे चमचे तूप\nचवीनुसार मीठ");
        alooParatha.setInstructions("1. गव्हाच्या पिठाची मऊ कणिक मळून 15 मिनिटे झाकून ठेवा.\n2. बटाट्यांत कांदा, मिरची, मसाले, कोथिंबीर आणि मीठ मिसळा.\n3. कणकेत सारण भरून हलक्या हाताने लाटा.\n4. तव्यावर तूप लावून दोन्ही बाजूंनी खरपूस भाजून दह्यासोबत सर्व्ह करा.");
        alooParatha.setSecretTip("उकडलेले बटाटे पूर्ण थंड झाल्यावरच कुस्करा म्हणजे पराठा फाटणार नाही.");
        alooParatha.setCookingNotes("दही किंवा लोण्यासोबत उत्तम लागतो.");

        RecipeEntity paneerParatha = starters.get(7);
        paneerParatha.setName("पालक पनीर पराठा");
        paneerParatha.setChef("आई");
        paneerParatha.setOccasion("डबा आणि रात्रीचे जेवण");
        paneerParatha.setIngredients("2 कप गव्हाचे पीठ\n1 कप पालक प्युरी\n150 ग्रॅम किसलेले पनीर\n1/2 चमचा ओवा\n1/2 चमचा आले पेस्ट\n1/2 चमचा चाट मसाला\n2 मोठे चमचे कोथिंबीर\n2 चमचे तूप\nचवीनुसार मीठ");
        paneerParatha.setInstructions("1. पालक प्युरी, ओवा आणि मीठ घालून मऊ कणिक मळा.\n2. पनीरमध्ये आले पेस्ट, चाट मसाला, कोथिंबीर आणि मीठ मिसळा.\n3. कणकेत सारण भरून हलके लाटा.\n4. मध्यम आचेवर तव्यावर तुपाने दोन्ही बाजूंनी भाजून चटणीसोबत सर्व्ह करा.");
        paneerParatha.setSecretTip("पनीरमधील जास्तीचे पाणी पिळून काढल्यास लाटणे सोपे होते.");
        paneerParatha.setCookingNotes("डब्यात मऊ राहण्यासाठी बटर पेपरमध्ये गुंडाळा.");
    }

    private static void applyGujarati(List<RecipeEntity> starters) {
        String[] names = {
                "દાદીની દાળ તડકા", "કડક મસાલા ચા", "કાંદા બટાકા પૌઆ", "તહેવારના બેસન લાડુ",
                "ક્લાસિક મસાલા ઓમલેટ", "પાલક ચીઝ ઓમલેટ", "આલુ પરાઠા", "પાલક પનીર પરાઠા"
        };
        String[] occasions = {
                "રોજિંદું સાદું ભોજન", "સવાર અને વરસાદી સાંજ", "ઝડપી સવારનો નાસ્તો", "દિવાળી અને તહેવારો",
                "ઝડપી પ્રોટીન નાસ્તો", "વર્કઆઉટ પછીનો નાસ્તો", "રવિવારનો નાસ્તો અને ટિફિન", "ટિફિન અને રાત્રિભોજન"
        };
        applyGenericRegionalOverlay(starters, names, occasions,
                "દાદી", "મમ્મી", "નોંધ: મૂળ વાનગીના પ્રમાણ મુજબ સામગ્રી અને રીત તૈયાર રાખો.");
    }

    private static void applyTamil(List<RecipeEntity> starters) {
        String[] names = {
                "பாட்டி பருப்பு தட்கா", "காரசாரமான மசாலா டீ", "வெங்காய உருளைக்கிழங்கு அவல்", "பண்டிகை கடலை மாவு லட்டு",
                "மசாலா ஆம்லெட்", "பசலைக்கீரை சீஸ் ஆம்லெட்", "ஆலூ பராத்தா", "பாலக் பனீர் பராத்தா"
        };
        String[] occasions = {
                "தினசரி எளிய உணவு", "காலை மற்றும் மழை மாலை", "விரைவான காலை உணவு", "தீபாவளி மற்றும் பண்டிகைகள்",
                "விரைவான புரத காலை உணவு", "உடற்பயிற்சிக்குப் பின்", "ஞாயிறு காலை உணவு", "மதிய டிபன் மற்றும் இரவு உணவு"
        };
        applyGenericRegionalOverlay(starters, names, occasions,
                "பாட்டி", "அம்மா", "குறிப்பு: செய்முறையில் உள்ள அளவுகளின்படி சமைக்கவும்.");
    }

    private static void applyBengali(List<RecipeEntity> starters) {
        String[] names = {
                "ঠাকুরমার ডাল তড়কা", "কড়া মশলা চা", "পেঁয়াজ আলুর চিঁড়ে", "উৎসবের বেসনের লাড্ডু",
                "মশলা অমলেট", "পালং চিজ অমলেট", "আলু পরোটা", "পালং পনির পরোটা"
        };
        String[] occasions = {
                "প্রতিদিনের আরামদায়ক খাবার", "সকাল ও বৃষ্টির বিকেল", "চটজলদি সকালের নাস্তা", "দীপাবলি ও উৎসব",
                "দ্রুত প্রোটিন নাস্তা", "ব্যায়ামের পরের খাবার", "রবিবারের নাস্তা ও টিফিন", "টিফিন ও রাতের খাবার"
        };
        applyGenericRegionalOverlay(starters, names, occasions,
                "ঠাকুরমা", "মা", "দ্রষ্টব্য: পরিমাণ অনুযায়ী উপকরণ ও ধাপ অনুসরণ করুন।");
    }

    private static void applyGenericRegionalOverlay(
            List<RecipeEntity> starters, String[] names, String[] occasions,
            String grandmaLabel, String momLabel, String noteLabel) {
        for (int i = 0; i < starters.size() && i < names.length; i++) {
            RecipeEntity r = starters.get(i);
            r.setName(names[i]);
            r.setOccasion(occasions[i]);
            if ("Dadi".equals(r.getChef()) || "Nani".equals(r.getChef())) {
                r.setChef(grandmaLabel);
            } else if ("Mom".equals(r.getChef())) {
                r.setChef(momLabel);
            }
            if (r.getCookingNotes() == null || r.getCookingNotes().trim().isEmpty()) {
                r.setCookingNotes(noteLabel);
            }
        }
    }
}
