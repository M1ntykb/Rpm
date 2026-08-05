import CryptoJS from 'crypto-js';

/**
 * 随机生成32位的字符串
 * @returns {string}
 */
const generateRandomString = () => {
  const characters = 'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789';
  let result = '';
  const charactersLength = characters.length;
  for (let i = 0; i < 32; i++) {
    result += characters.charAt(Math.floor(Math.random() * charactersLength));
  }
  return result;
};

/**
 * 随机生成aes 密钥
 * @returns {string}
 */
export const generateAesKey = () => {
  return CryptoJS.enc.Utf8.parse(generateRandomString());
};

/**
 * 加密base64
 * @returns {string}
 */
export const encryptBase64 = (str: CryptoJS.lib.WordArray) => {
  return CryptoJS.enc.Base64.stringify(str);
};

/**
 * 解密base64
 */
export const decryptBase64 = (str: string) => {
  return CryptoJS.enc.Base64.parse(str);
};

/**
 * 使用密钥对数据进行加密（AES/CBC/Pkcs7，协议 v2）
 *
 * 安全：替代 ECB（相同明文块产生相同密文块，泄露结构模式）。
 * payload = Base64(IV(16字节) || 密文)，IV 每消息随机生成并前置传输，
 * 与服务端 EncryptUtils.decryptByAesCbc 对应。
 *
 * @param message
 * @param aesKey
 * @returns {string}
 */
export const encryptWithAes = (message: string, aesKey: CryptoJS.lib.WordArray) => {
  const iv = CryptoJS.lib.WordArray.random(16);
  const encrypted = CryptoJS.AES.encrypt(message, aesKey, {
    iv,
    mode: CryptoJS.mode.CBC,
    padding: CryptoJS.pad.Pkcs7
  });
  // IV 前置与密文拼接后统一 Base64
  return CryptoJS.enc.Base64.stringify(iv.concat(encrypted.ciphertext));
};

/**
 * 使用密钥对数据进行解密（AES/CBC/Pkcs7，协议 v2：Base64(IV||密文)）
 * @param message
 * @param aesKey
 * @returns {string}
 */
export const decryptWithAes = (message: string, aesKey: CryptoJS.lib.WordArray) => {
  const payload = CryptoJS.enc.Base64.parse(message);
  const iv = CryptoJS.lib.WordArray.create(payload.words.slice(0, 4), 16);
  const ciphertext = CryptoJS.lib.WordArray.create(payload.words.slice(4), payload.sigBytes - 16);
  const decrypted = CryptoJS.AES.decrypt(CryptoJS.lib.CipherParams.create({ ciphertext }), aesKey, {
    iv,
    mode: CryptoJS.mode.CBC,
    padding: CryptoJS.pad.Pkcs7
  });
  return decrypted.toString(CryptoJS.enc.Utf8);
};
