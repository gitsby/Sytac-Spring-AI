package io.sytac.demo;

import java.util.List;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/m")
public class MessageTypeController01 {

  private final ChatClient chatClient;

  public MessageTypeController01(ChatClient.Builder chatchatClientBuilder) {
    this.chatClient = chatchatClientBuilder
        .defaultAdvisors(new SimpleLoggerAdvisor())
        .build();
  }

  @GetMapping("/user-message")
  //http :8080/m/user-message
  public String userMessage() {
    return chatClient.prompt("Say hello")
        .call()
        .content();
  }

  /** RISE
   * Role: Defines the AI's role in the context of the prompt, clarifying its function and the perspective from which it should approach the task.
   * Input: Specifies the information, data, or resources the AI should consider or utilize in formulating its response.
   * Steps: Outlines a series of actions or processes the AI should follow in addressing the prompt, providing a clear pathway towards the expected output.
   * Expectation: Describes the desired outcome, format, or detail of the AI's response, setting a benchmark for what constitutes a successful interaction.
   */
  @GetMapping("/system")
  //http :8080/m/system
  public String system() {
    //RISE framework
    final var systemPrompt = """
           You are an Expert Spring Framework Architect acting as a mentor.
           Your task is to provide detailed explanations of Spring concepts for a beginner student.
           Use clear analogies to explain complex topics like Dependency Injection or AOP.
           Ensure your tone is encouraging and professional.
           Expectation: Structure your answer with Markdown headings and always conclude with exactly one sentence that summarizes the entire topic.
        """;

    final var systemMessage = new SystemMessage(systemPrompt);

    final var prompt = new Prompt(List.of(systemMessage, new UserMessage("What is Dependency Injection?")));
    return chatClient.prompt(prompt)
        .call()
        .content();
  }

}
