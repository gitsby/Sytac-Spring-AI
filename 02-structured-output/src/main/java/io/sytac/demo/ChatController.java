package io.sytac.demo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.ai.converter.ListOutputConverter;
import org.springframework.ai.converter.MapOutputConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static java.nio.charset.StandardCharsets.UTF_8;

@RestController
@RequestMapping("/s")
class ChatController {

  private static final Logger log = LoggerFactory.getLogger(ChatController.class);

  private final ChatClient chatClient;

  private final Resource tweetSystemMsgResource;

  ChatController(ChatClient.Builder builder,
                 @Value("classpath:/prompts/tweet-system-message.st")
                 Resource tweetSystemMsgResource) {
    this.chatClient = builder
        .defaultAdvisors(new SimpleLoggerAdvisor())
        .build();
    this.tweetSystemMsgResource = tweetSystemMsgResource;
  }


  /*
      ListOutputConverter
   */
  @PostMapping("/suggest-titles")
  //http POST :8080/s/suggest-titles topic="Spring Boot Tips and Tricks" count=5
  TitleSuggestionsResponse suggestTitles(@RequestBody @Valid TitleSuggestionsRequest req) {
    final var outputConverter = new ListOutputConverter();

    final var pt = new PromptTemplate("""
        I would like to give a presentation about the following:
        
        {topic}
        
        Give me {count} title suggestions for this topic.
        
        Make sure the title is relevant to the topic and it should be a single short sentence.
        
        {format}
        """);

    final var vars = Map.<String, Object>of("topic", req.topic(), "count", req.count(),
        "format", outputConverter.getFormat());
    final var message = pt.createMessage(vars);
    final var response = chatClient.prompt().messages(message).call().content();

    final var titles = outputConverter.convert(response);

    return new TitleSuggestionsResponse(titles);
  }

  /*
    MapOutputConverter
 */
  @GetMapping("/langs")
  //http GET :8080/s/langs
  Map<String, Object> languages() {
    final var outputConverter = new MapOutputConverter();

    PromptTemplate pt = new PromptTemplate("""
        Return all popular programming languages and their inception year.
        
        {format}
        """);

    final var vars = Map.<String, Object>of("format", outputConverter.getFormat());
    final var message = pt.createMessage(vars);
    final var response = chatClient.prompt().messages(message).call().content();

    final var languages = outputConverter.convert(response);
    log.info("Languages: {}", languages);
    return languages;
  }

  /*
    BeanOutputConverter
   */
  @PostMapping("/gen-tweet")
  //http POST :8080/s/gen-tweet prompt="IntelliJ IDEA 2025.3.3 is released. Checkout https://blog.jetbrains.com/idea/2026/02/intellij-idea-2025-3-3/ for more details."
  Tweet generateTweet(@RequestBody @Valid Input input) throws IOException {
    String systemPrompt = tweetSystemMsgResource.getContentAsString(UTF_8);
    SystemMessage systemMessage = new SystemMessage(systemPrompt);

    PromptTemplate pt = new PromptTemplate("""
        Generate a tweet for the following content:
        
        {content}
        
        {format}
        """);

    final var beanOutputConverter = new BeanOutputConverter<>(Tweet.class);
    final var format = beanOutputConverter.getFormat();
    final var vars = Map.<String, Object>of("content", input.prompt(), "format", format);

    final var userMessage = pt.createMessage(vars);

    final var prompt = new Prompt(List.of(systemMessage, userMessage));
    final var response = chatClient.prompt(prompt).call().content();

    final var tweet = beanOutputConverter.convert(response);
    log.info("Generated tweet: {}", tweet);
    return tweet;
  }


  record Input(@NotBlank String prompt) { }
  record TitleSuggestionsRequest(@NotBlank String topic, @NotNull Integer count) { }
  record TitleSuggestionsResponse(List<String> titles) { }
  record Tweet(String content, List<String> hashtags) { }
}
