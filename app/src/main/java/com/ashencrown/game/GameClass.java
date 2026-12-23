package com.ashencrown.game;

public enum GameClass {
    KNIGHT("CAVALEIRO", "Espada e escudo", 8, 8, 3.0f, 100, 0xFFB4C0C8, "POSTURA"),
    BARBARIAN("BARBARO", "Machados pesados", 13, 3, 2.5f, 115, 0xFFC26B42, "FURIA"),
    ASSASSIN("ASSASSINO", "Adagas e velocidade", 7, 4, 3.8f, 95, 0xFF8D79A8, "PASSO SOMBRIO"),
    ARCHER("ARQUEIRO", "Arco e precisao", 9, 4, 3.2f, 100, 0xFF85A875, "DISPARO"),
    MAGE("MAGO", "Magia rara e perigosa", 11, 2, 2.8f, 85, 0xFF7F8FCB, "RUPTURA ARCANA"),
    PALADIN("PALADINO", "Aco e poder sagrado", 8, 9, 2.7f, 105, 0xFFD8B66E, "JULGAMENTO"),
    DARK_KNIGHT("CAVALEIRO NEGRO", "Maldições e aco", 10, 7, 2.7f, 105, 0xFF777184, "MARCA SOMBRIA"),
    LANCER("LANCEIRO", "Alcance e controle", 9, 5, 3.1f, 100, 0xFF7798A3, "IMPALAMENTO");

    public final String title;
    public final String subtitle;
    public final int attack;
    public final int defence;
    public final float speed;
    public final int maxStamina;
    public final int color;
    public final String skill;

    GameClass(String title, String subtitle, int attack, int defence,
              float speed, int maxStamina, int color, String skill) {
        this.title = title;
        this.subtitle = subtitle;
        this.attack = attack;
        this.defence = defence;
        this.speed = speed;
        this.maxStamina = maxStamina;
        this.color = color;
        this.skill = skill;
    }

    public static GameClass safeValue(int ordinal) {
        GameClass[] values = values();
        return values[Math.max(0, Math.min(values.length - 1, ordinal))];
    }
}
