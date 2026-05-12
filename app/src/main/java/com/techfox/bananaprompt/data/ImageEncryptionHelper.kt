package com.techfox.bananaprompt.data

import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

object ImageEncryptionHelper {
    private val keyBytes = "BananaPrompt1234".toByteArray() // 16 bytes for AES-128
    private val ivBytes = "BananaPromptIv12".toByteArray() // 16 bytes for IV
    private val secretKey = SecretKeySpec(keyBytes, "AES")
    private val ivSpec = IvParameterSpec(ivBytes)

    fun encrypt(input: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, ivSpec)
        return cipher.doFinal(input)
    }

    fun decrypt(input: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.DECRYPT_MODE, secretKey, ivSpec)
        return cipher.doFinal(input)
    }
}
