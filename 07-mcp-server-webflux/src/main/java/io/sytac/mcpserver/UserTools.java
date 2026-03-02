package io.sytac.mcpserver;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

@Component
public class UserTools {

  private static final Logger log = LoggerFactory.getLogger(UserTools.class);

  private final UserRepository userRepository;

  public UserTools(UserRepository videoRepository) {
    this.userRepository = videoRepository;
  }

  @Tool(name = "get_all_Sytac_users", description = "Get all users from Sytac")
  public List<Users> getAllVideos() {
    log.info("Getting all users");
    return userRepository.findAll();
  }

  @Tool(name = "search_Sytac_user", description = "Search Sytac user by email")
  public Users searchVideos(String email) {
    log.info("Searching videos by email: {}", email);
    return userRepository.findByEmail(email).orElse(null);
  }

}
