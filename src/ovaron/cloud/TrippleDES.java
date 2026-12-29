/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package ovaron.cloud;

import java.io.UnsupportedEncodingException;
import java.security.InvalidKeyException;
import java.security.spec.KeySpec;
import java.util.Base64;
import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.DESedeKeySpec;

/**
 * Legacy DESede-based encoder retained for compatibility with stored cloud
 * settings.
 *
 * <p>This class is not a general-purpose password-storage facility. Its fixed
 * key and cipher configuration are part of the existing local-settings
 * format; replacing or changing them requires a compatible settings
 * migration.</p>
 */
public class TrippleDES {

    private static final String UNICODE_FORMAT = "UTF8";
    public static final String DESEDE_ENCRYPTION_SCHEME = "DESede";
    private final KeySpec ks;
    private final SecretKeyFactory skf;
    private final Cipher cipher;
    byte[] arrayBytes;
    private final String myEncryptionKey;
    private final String myEncryptionScheme;
    SecretKey key;

    /**
     * Initializes the legacy Triple-DES cipher and its configured key material.
     *
     * @throws Exception if the cipher or key cannot be initialized
     */
    public TrippleDES() throws Exception {
        myEncryptionKey = "wYSVoYc8t0trg8Bemvux93C9";
        myEncryptionScheme = DESEDE_ENCRYPTION_SCHEME;
        arrayBytes = myEncryptionKey.getBytes(UNICODE_FORMAT);
        ks = new DESedeKeySpec(arrayBytes);
        skf = SecretKeyFactory.getInstance(myEncryptionScheme);
        cipher = Cipher.getInstance(myEncryptionScheme);
        key = skf.generateSecret(ks);
    }


    /**
     * Encrypts text using this instance's configured Triple-DES cipher.
     *
     * @param unencryptedString clear-text value
     * @return encrypted value encoded as text
     */
    public String encrypt(String unencryptedString) {
        String encryptedString = null;
        try {
            cipher.init(Cipher.ENCRYPT_MODE, key);
            byte[] plainText = unencryptedString.getBytes(UNICODE_FORMAT);
            byte[] encryptedText = cipher.doFinal(plainText);
            encryptedString = Base64.getEncoder().encodeToString(encryptedText);
            
        } catch (InvalidKeyException | UnsupportedEncodingException | IllegalBlockSizeException | BadPaddingException e) {
            //e.printStackTrace();
        }
        return encryptedString;
    }


    /**
     * Decrypts text produced by {@link #encrypt(String)}.
     *
     * @param encryptedString encoded encrypted value
     * @return decrypted clear text
     */
    public String decrypt(String encryptedString) {
        String decryptedText=null;
        try {
            cipher.init(Cipher.DECRYPT_MODE, key);
            Base64.getEncoder().encode(encryptedString.getBytes());
            byte[] encryptedText = Base64.getDecoder().decode(encryptedString);
            byte[] plainText = cipher.doFinal(encryptedText);
            decryptedText= new String(plainText);
        } catch (InvalidKeyException | IllegalBlockSizeException | BadPaddingException e) {
            //e.printStackTrace();
        }
        return decryptedText;
    }


    /**
     * Exercises the legacy cipher implementation with a sample value.
     *
     * @param args command-line arguments (unused)
     * @throws Exception if cipher initialization or the demonstration fails
     */
    public static void main(String args []) throws Exception
    {
        /*
        TrippleDES td= new TrippleDES();

        String target="This is a testing message.";
        String encrypted=td.encrypt(target);
        String decrypted=td.decrypt(encrypted);

        System.out.println("String To Encrypt: "+ target);
        System.out.println("Encrypted String:" + encrypted);
        System.out.println("Decrypted String:" + decrypted);
        */
    }

}