package com.techfox.bananaprompt.data

import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

object ImageEncryptionHelper {
    private val keyBytes = "BananaPrompt1234".toByteArray() // 16 bytes for AES-128
    private val secretKey = SecretKeySpec(keyBytes, "AES")

    fun encrypt(input: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        return cipher.doFinal(input)
    }

    fun decrypt(input: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES")
        cipher.init(Cipher.DECRYPT_MODE, secretKey)
        return cipher.doFinal(input)
    }
}
