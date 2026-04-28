"""
AES-256 加密解密工具模块
用于敏感配置（支付密钥、私钥等）的加密存储
"""
import base64
from Crypto.Cipher import AES
from Crypto.Util.Padding import pad, unpad
from Crypto.Random import get_random_bytes

from config import AES_SECRET_KEY


class AESCipher:
    """
    AES-256-CBC 加密解密类
    
    密钥长度：32 字节（AES-256）
    块大小：16 字节（AES 标准）
    IV：16 字节随机初始化向量
    """
    
    def __init__(self, key: bytes = None):
        """
        初始化 AES 加密器
        
        :param key: 32 字节密钥，默认从 config.py 读取
        """
        if key is None:
            # 确保密钥长度为 32 字节
            key_str = AES_SECRET_KEY
            if len(key_str) < 32:
                key_str = key_str.ljust(32, '0')
            elif len(key_str) > 32:
                key_str = key_str[:32]
            key = key_str.encode('utf-8')
        
        self.key = key
    
    def encrypt(self, data: str) -> str:
        """
        加密数据
        
        :param data: 待加密的字符串（如 JSON 配置）
        :return: Base64 编码的加密结果（IV + 密文）
        """
        # 生成随机 IV（16 字节）
        iv = get_random_bytes(16)
        
        # 创建 AES 加密器
        cipher = AES.new(self.key, AES.MODE_CBC, iv)
        
        # 加密数据（自动 PKCS7 填充）
        ciphertext = cipher.encrypt(pad(data.encode('utf-8'), AES.block_size))
        
        # 将 IV 和密文拼接后 Base64 编码
        encrypted = base64.b64encode(iv + ciphertext).decode('utf-8')
        
        return encrypted
    
    def decrypt(self, encrypted_data: str) -> str:
        """
        解密数据
        
        :param encrypted_data: Base64 编码的加密结果（IV + 密文）
        :return: 解密后的字符串
        """
        # Base64 解码
        raw = base64.b64decode(encrypted_data)
        
        # 提取 IV（前 16 字节）和密文
        iv = raw[:16]
        ciphertext = raw[16:]
        
        # 创建 AES 解密器
        cipher = AES.new(self.key, AES.MODE_CBC, iv)
        
        # 解密数据（自动去除 PKCS7 填充）
        decrypted = unpad(cipher.decrypt(ciphertext), AES.block_size)
        
        return decrypted.decode('utf-8')


# 全局 AES 加密器实例
_aes_cipher = None


def get_aes_cipher() -> AESCipher:
    """
    获取全局 AES 加密器实例（单例模式）
    
    :return: AESCipher 实例
    """
    global _aes_cipher
    if _aes_cipher is None:
        _aes_cipher = AESCipher()
    return _aes_cipher


def aes_encrypt(data: str) -> str:
    """
    快速加密函数
    
    :param data: 待加密的字符串
    :return: Base64 编码的加密结果
    """
    return get_aes_cipher().encrypt(data)


def aes_decrypt(encrypted_data: str) -> str:
    """
    快速解密函数
    
    :param encrypted_data: Base64 编码的加密结果
    :return: 解密后的字符串
    """
    return get_aes_cipher().decrypt(encrypted_data)
