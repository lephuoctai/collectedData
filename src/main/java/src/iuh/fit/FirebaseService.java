package src.iuh.fit;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.firestore.Firestore;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.cloud.FirestoreClient;
import src.iuh.fit.model.SensorReading;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ExecutionException;

public class FirebaseService {

    private static FirebaseService instance;
    private Firestore db;

    private FirebaseService() {
        try {
            FileInputStream serviceAccount = new FileInputStream("D:\\testGPIO\\collectedData\\authfbase-774b1-firebase-adminsdk-g2201-1782b59b2d.json");

            FirebaseOptions options = FirebaseOptions.builder()
                    .setCredentials(GoogleCredentials.fromStream(serviceAccount))
                    .build();

            FirebaseApp.initializeApp(options);
            db = FirestoreClient.getFirestore();
            System.out.println("Firebase initialized successfully.");
        } catch (IOException e) {
            System.err.println("Error initializing Firebase: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public static FirebaseService getInstance() {
        if (instance == null) {
            instance = new FirebaseService();
        }
        return instance;
    }

    public void saveSensorReading(SensorReading reading) {
        try {
            db.collection("sensorReadings").add(reading.toMap()).get();
            System.out.println("Sensor reading saved to Firestore.");
        } catch (InterruptedException | ExecutionException e) {
            System.err.println("Error saving sensor reading to Firestore: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
