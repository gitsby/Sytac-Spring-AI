package io.sytac.mcpserver;

import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.util.List;

@SpringBootApplication
public class SytacMcpServerWebfluxApplication {

  static void main(String[] args) {
    SpringApplication.run(SytacMcpServerWebfluxApplication.class, args);
  }

  @Bean
  public List<ToolCallback> toolCallbacks(UserTools userTools) {
    return List.of(ToolCallbacks.from(userTools));
  }
}
