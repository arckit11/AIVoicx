package com.vnova.execution.commerce.dto;

public class ProductAssistantResponse {

    private String transcript;
    private String assistantResponse;
    private boolean toolInvoked;
    private String toolName;
    private String model;
    private String responseId;
    private ProductSearchResponse searchResult;

    public String getTranscript() {
        return transcript;
    }

    public void setTranscript(String transcript) {
        this.transcript = transcript;
    }

    public String getAssistantResponse() {
        return assistantResponse;
    }

    public void setAssistantResponse(String assistantResponse) {
        this.assistantResponse = assistantResponse;
    }

    public boolean isToolInvoked() {
        return toolInvoked;
    }

    public void setToolInvoked(boolean toolInvoked) {
        this.toolInvoked = toolInvoked;
    }

    public String getToolName() {
        return toolName;
    }

    public void setToolName(String toolName) {
        this.toolName = toolName;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getResponseId() {
        return responseId;
    }

    public void setResponseId(String responseId) {
        this.responseId = responseId;
    }

    public ProductSearchResponse getSearchResult() {
        return searchResult;
    }

    public void setSearchResult(ProductSearchResponse searchResult) {
        this.searchResult = searchResult;
    }
}
