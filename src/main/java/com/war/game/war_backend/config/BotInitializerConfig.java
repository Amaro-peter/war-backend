package com.war.game.war_backend.config;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.war.game.war_backend.model.Player;
import com.war.game.war_backend.model.Role;
import com.war.game.war_backend.model.enums.PlayerType;
import com.war.game.war_backend.repository.PlayerRepository;
import com.war.game.war_backend.repository.RoleRepository;

/**
 * Creates the AI players used by single player mode (same accounts as db/init.sql), so they exist
 * in every database the application runs against. Idempotent: existing bots are left untouched.
 */
@Configuration
public class BotInitializerConfig {

  private record BotAccount(String username, String email) {}

  private static final List<BotAccount> BOTS =
      List.of(
          new BotAccount("GabrielBOT", "gabriel.bot@war.com"),
          new BotAccount("LucasBOT", "lucas.bot@war.com"),
          new BotAccount("PedroBOT", "pedro.bot@war.com"),
          new BotAccount("SofiaBOT", "sofia.bot@war.com"),
          new BotAccount("JuliaBOT", "julia.bot@war.com"),
          new BotAccount("LauraBOT", "laura.bot@war.com"));

  @Bean
  @Order(4) // Depois do DataInitializerConfig, que cria a ROLE_USER
  CommandLineRunner botInitializer(
      PlayerRepository playerRepository,
      RoleRepository roleRepository,
      PasswordEncoder passwordEncoder) {
    return args -> {
      Role userRole =
          roleRepository
              .findByName("ROLE_USER")
              .orElseGet(
                  () -> {
                    Role role = new Role();
                    role.setName("ROLE_USER");
                    return roleRepository.save(role);
                  });

      for (BotAccount account : BOTS) {
        if (playerRepository.findByUsername(account.username()).isPresent()) {
          continue;
        }
        // Bots never log in: the password is random and never stored in plain text.
        Player bot =
            new Player(
                account.username(),
                account.email(),
                passwordEncoder.encode(UUID.randomUUID().toString()));
        bot.setType(PlayerType.AI_EASY);
        bot.setRoles(new HashSet<>(Set.of(userRole)));
        playerRepository.save(bot);
      }
    };
  }
}
