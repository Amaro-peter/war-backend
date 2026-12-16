package com.war.game.war_backend.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.war.game.war_backend.model.Game;
import com.war.game.war_backend.model.Player;
import com.war.game.war_backend.model.Role;
import com.war.game.war_backend.model.enums.PlayerType;
import com.war.game.war_backend.repository.PlayerRepository;
import com.war.game.war_backend.services.GameService;

/**
 * The single player mode adds these bots by username, so they must exist in every database the
 * application starts against (Railway never runs db/init.sql).
 */
@SpringBootTest
@ActiveProfiles("test")
@Import(BaseTestConfiguration.class)
@Transactional
class BotInitializerIntegrationTest {

  private static final List<String> BOT_USERNAMES =
      List.of("GabrielBOT", "LucasBOT", "PedroBOT", "SofiaBOT", "JuliaBOT", "LauraBOT");

  @Autowired private PlayerRepository playerRepository;
  @Autowired private GameService gameService;
  @Autowired private PasswordEncoder passwordEncoder;

  @Autowired
  @Qualifier("botInitializer")
  private CommandLineRunner botInitializer;

  @Test
  void startupCreatesEveryBotAsAnEasyAiWithTheUserRole() {
    for (String username : BOT_USERNAMES) {
      Player bot = playerRepository.findByUsername(username).orElseThrow();
      assertThat(bot.getType()).as(username).isEqualTo(PlayerType.AI_EASY);
      assertThat(bot.getRoles()).extracting(Role::getName).as(username).contains("ROLE_USER");
    }
  }

  @Test
  void runningTheInitializerAgainDoesNotDuplicateBots() throws Exception {
    long before = playerRepository.count();

    botInitializer.run();

    assertThat(playerRepository.count()).isEqualTo(before);
  }

  @Test
  void aLobbyOwnerCanAddASeededBot() {
    Player owner =
        playerRepository.save(
            new Player("lobbyowner", "owner@example.com", passwordEncoder.encode("secret123")));
    Game lobby = gameService.createNewLobby("Single player", owner);

    Game updated = gameService.addBotToLobby(lobby.getId(), owner.getUsername(), "GabrielBOT");

    assertThat(updated.getPlayerGames())
        .extracting(pg -> pg.getPlayer().getUsername())
        .contains("GabrielBOT");
  }
}
