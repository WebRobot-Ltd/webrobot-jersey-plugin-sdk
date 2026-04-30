package eu.webrobot.plugin.jersey;

/** Facade over the platform's LLM inference endpoint. */
public interface LlmService {

    /** Infer using the platform's auto-detected provider. */
    String infer(String prompt);

    /** Infer with an explicit system prompt. */
    String infer(String prompt, String systemPrompt);

    /**
     * Infer with a specific provider and optional model.
     *
     * @param provider one of: {@code groq}, {@code openai}, {@code anthropic}, {@code togetherai}
     * @param model    provider-specific model name, or {@code null} for the provider default
     */
    String infer(String prompt, String systemPrompt, String provider, String model);

    /** Returns true if at least one LLM provider is configured in the platform. */
    boolean isAvailable();
}
