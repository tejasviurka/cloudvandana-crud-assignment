package com.cloudvandana.crud.service;

import java.io.Serializable;

/**
 * Stored as an HttpSession attribute — never sent to the browser. Only the
 * JSESSIONID cookie leaves the server; the access/refresh tokens stay here.
 */
public class SalesforceSession implements Serializable {

    private String accessToken;
    private String refreshToken;
    private String instanceUrl;
    private String identityUrl;
    private String oauthState; // CSRF guard for the authorize -> callback round trip

    public String getAccessToken() { return accessToken; }
    public void setAccessToken(String accessToken) { this.accessToken = accessToken; }

    public String getRefreshToken() { return refreshToken; }
    public void setRefreshToken(String refreshToken) { this.refreshToken = refreshToken; }

    public String getInstanceUrl() { return instanceUrl; }
    public void setInstanceUrl(String instanceUrl) { this.instanceUrl = instanceUrl; }

    public String getIdentityUrl() { return identityUrl; }
    public void setIdentityUrl(String identityUrl) { this.identityUrl = identityUrl; }

    public String getOauthState() { return oauthState; }
    public void setOauthState(String oauthState) { this.oauthState = oauthState; }

    public boolean isAuthenticated() {
        return accessToken != null && instanceUrl != null;
    }
}
