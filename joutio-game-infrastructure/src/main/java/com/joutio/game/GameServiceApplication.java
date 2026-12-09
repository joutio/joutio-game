package com.joutio.game;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Service game : les parties en duel, leurs manches et leur score. */
@SpringBootApplication
public class GameServiceApplication {

    static void main(String[] args) {
        SpringApplication.run(GameServiceApplication.class, args);
    }
}
