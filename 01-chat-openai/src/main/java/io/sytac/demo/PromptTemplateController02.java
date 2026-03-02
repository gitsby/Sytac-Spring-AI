package io.sytac.demo;

import static java.nio.charset.StandardCharsets.UTF_8;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/p")
class PromptTemplateController02 {

  private final ChatClient chatClient;

  private final Resource tweetSystemMsgResource;

  PromptTemplateController02(ChatClient.Builder builder,
                             @Value("classpath:/prompts/tweet-system-message.st")
                     Resource tweetSystemMsgResource) {
    this.chatClient = builder
        .defaultAdvisors(new SimpleLoggerAdvisor())
        .build();
    this.tweetSystemMsgResource = tweetSystemMsgResource;
  }

  /**
   * Prompt template usage
   */
  @PostMapping("/suggest-titles")
  //http POST :8080/p/suggest-titles topic="Spring Boot Tips and Tricks" count=5
  Output suggestTitles(@RequestBody @Valid TitleSuggestionsRequest req) {

    final var pt = new PromptTemplate("""
        I would like to give a presentation about the following:
        
        {topic}
        
        Give me {count} title suggestions for this topic.
        
        Make sure the title is relevant to the topic and it should be a single short sentence.
        """);

    final var vars = Map.<String, Object>of("topic", req.topic(), "count", req.count());
    final var message = pt.createMessage(vars);
    final var response = chatClient.prompt().messages(message).call().content();

    return new Output(response);
  }

  /**
   * External prompt template
   */
  @PostMapping("/gen-tweet")
  //http POST :8080/p/gen-tweet prompt="IntelliJ IDEA 2025.3.3 is released. Checkout https://blog.jetbrains.com/idea/2026/02/intellij-idea-2025-3-3/ for more details."
  Output generateTweet(@RequestBody @Valid Input input) throws IOException {
    final var systemPrompt = tweetSystemMsgResource.getContentAsString(UTF_8);
    final var systemMessage = new SystemMessage(systemPrompt);
    final var userMessage = new UserMessage(input.prompt());

    final var prompt = new Prompt(List.of(systemMessage, userMessage));
    final var response = chatClient.prompt(prompt).call().content();

    return new Output(response);
  }

  record Input(@NotBlank String prompt) { }
  record Output(String content) { }
  record TitleSuggestionsRequest(@NotBlank String topic, @NotNull Integer count) { }

}
