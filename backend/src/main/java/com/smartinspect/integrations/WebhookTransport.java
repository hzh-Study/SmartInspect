package com.smartinspect.integrations;

import java.net.URI;

interface WebhookTransport {
    int send(String provider,URI url,String secret,String payload,long timestamp) throws Exception;
}
