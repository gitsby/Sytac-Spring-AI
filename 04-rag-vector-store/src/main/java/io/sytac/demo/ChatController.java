package io.sytac.demo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/r")
class ChatController {

  private static final Logger log = LoggerFactory.getLogger(ChatController.class);

  private final ChatClient chatClient;

  private final EmbeddingModel embeddingModel;

  private final VectorStore vectorStore;

  ChatController(ChatClient.Builder builder,
                 ChatMemory chatMemory,
                 VectorStore vectorStore,
                 EmbeddingModel embeddingModel, VectorStore vectorStore1) {
    this.embeddingModel = embeddingModel;
    this.vectorStore = vectorStore1;
    this.chatClient = builder
        .defaultAdvisors(
            MessageChatMemoryAdvisor.builder(chatMemory).build(),
            QuestionAnswerAdvisor.builder(vectorStore).build(),
            new SimpleLoggerAdvisor()
        )
        .build();
  }

  @PostMapping("/chat")
    //http POST :8080/r/chat prompt="How to contact Maxim?"
    //http POST :8080/r/chat prompt="How many years of experience Maxim has?"
    //http POST :8080/r/chat prompt="Does Maxim have domestic pets?"
  ResponseEntity<Output> chat(@RequestBody @Valid Input input,
                              @CookieValue(name = "X-CONV-ID", required = false) String convId) {
    String conversationId = convId == null ? UUID.randomUUID().toString() : convId;
    var response = this.chatClient.prompt()
        .user(input.prompt())
        .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
        .call().content();
    ResponseCookie cookie = ResponseCookie.from("X-CONV-ID", conversationId)
        .path("/")
        .maxAge(3600)
        .build();
    var htmlResponse = MarkdownHelper.toHTML(response);
    Output output = new Output(htmlResponse);
    return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, cookie.toString()).body(output);
  }

  @GetMapping("/embedding")
  //http GET :8080/r/embedding
  public Map<String, Object> embed(
      @RequestParam(value = "message", defaultValue = "Tell me a joke") String message) {

    final var floats1 = embeddingModel.embed("My name is Maxim");
    final var floats2 = embeddingModel.embed(List.of("My name is Maxim", "I am a software engineer"));
    final var doc = new Document("My name is Maxim", Map.of("source", "uploaded-docs"));
    final var floats3 = embeddingModel.embed(doc);

    final var req = new EmbeddingRequest(List.of("My name is Maxim", "I am a software engineer"), null);
    final var response = embeddingModel.call(req);

    final var embeddingResponse = this.embeddingModel.embedForResponse(List.of(message));
    return Map.of("embedding", embeddingResponse);
  }

  @GetMapping("/search")
  //http GET :8080/r/search query=="Domestic animal"
  ResponseEntity<Output> searchVectorStore(@RequestParam String query) {
    log.info("Searching vector store for query: {}", query);
    final var results = vectorStore.similaritySearch(query);
    final var content = results.stream()
        .map(Document::getText)
        .collect(Collectors.joining("\n\n"));
    final var output = new Output(content);
    return ResponseEntity.ok().body(output);
  }


  record Input(@NotBlank String prompt) { }

  record Output(String content) { }

}
