package com.smartinspect.ai;

public interface AiTextProvider {
    boolean configured();
    String model();
    String complete(String instruction,String context,String question);
    boolean visionConfigured();
    String visionModel();
    String inspectImage(byte[] image,String contentType,String question);
}
