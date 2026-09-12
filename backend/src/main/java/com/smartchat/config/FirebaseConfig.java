package com.smartchat.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.*;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.FirebaseDatabase;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.*;
import java.io.*;

@Configuration
@RequiredArgsConstructor
public class FirebaseConfig {
    private final SmartChatProperties properties;
    @Bean public FirebaseApp firebaseApp() throws IOException {
        if (!FirebaseApp.getApps().isEmpty()) return FirebaseApp.getInstance();
        String path = properties.firebase().credentialsPath();
        GoogleCredentials credentials;
        if (path == null || path.isBlank()) credentials = GoogleCredentials.getApplicationDefault();
        else try (InputStream stream = new FileInputStream(path)) { credentials = GoogleCredentials.fromStream(stream); }
        return FirebaseApp.initializeApp(FirebaseOptions.builder().setCredentials(credentials)
            .setProjectId(properties.firebase().projectId()).setDatabaseUrl(properties.firebase().databaseUrl()).build());
    }
    @Bean public FirebaseAuth firebaseAuth(FirebaseApp app) { return FirebaseAuth.getInstance(app); }
    @Bean public FirebaseDatabase firebaseDatabase(FirebaseApp app) { return FirebaseDatabase.getInstance(app); }
}
