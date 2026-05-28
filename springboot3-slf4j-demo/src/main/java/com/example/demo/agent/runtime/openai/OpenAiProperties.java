package com.example.demo.agent.runtime.openai;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.openai")
public class OpenAiProperties {

    private boolean enabled = true;
    private String apiKey;
    private String baseUrl = "https://api.openai.com";
    private String responsesModel = "gpt-5.5";
    private String ttsModel = "gpt-4o-mini-tts";
    private String ttsVoice = "marin";
    private String ttsFormat = "mp3";

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getResponsesModel() {
        return responsesModel;
    }

    public void setResponsesModel(String responsesModel) {
        this.responsesModel = responsesModel;
    }

    public String getTtsModel() {
        return ttsModel;
    }

    public void setTtsModel(String ttsModel) {
        this.ttsModel = ttsModel;
    }

    public String getTtsVoice() {
        return ttsVoice;
    }

    public void setTtsVoice(String ttsVoice) {
        this.ttsVoice = ttsVoice;
    }

    public String getTtsFormat() {
        return ttsFormat;
    }

    public void setTtsFormat(String ttsFormat) {
        this.ttsFormat = ttsFormat;
    }
}
