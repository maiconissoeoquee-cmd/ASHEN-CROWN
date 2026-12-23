package com.ashencrown.game;

final class Enemy {
    final String name;
    final int maxHp;
    final int damage;
    final int rewardXp;
    final int rewardCoins;
    final int color;
    float x;
    float y;
    float attackCooldown;
    int hp;

    Enemy(String name, float x, float y, int hp, int damage,
          int rewardXp, int rewardCoins, int color) {
        this.name = name;
        this.x = x;
        this.y = y;
        this.hp = hp;
        this.maxHp = hp;
        this.damage = damage;
        this.rewardXp = rewardXp;
        this.rewardCoins = rewardCoins;
        this.color = color;
    }
}
