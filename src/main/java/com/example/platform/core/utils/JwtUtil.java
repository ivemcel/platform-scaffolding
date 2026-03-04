package com.example.platform.core.utils;


import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.Claim;
import com.auth0.jwt.interfaces.DecodedJWT;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;


public class JwtUtil {

    public static final String SECRET = "FFCS_secret123";  // token秘钥，请勿泄露，请勿随便修改 backups:FFCS_secret123
    public static final int calendarField = Calendar.DATE;  // token 过期时间: 1天
    public static final int calendarInterval = 1;

    /**
     * JWT生成Token
     * JWT构成: header, payload, signature
     *
     * @param user_id 登录成功后用户user_id, 参数user_id不可传空
     */
    public static String createToken(String user_id) {
        // 获取当前时间，并将时间向前推10分钟，作为签发时间（iat）
        Calendar signTime = Calendar.getInstance();
        signTime.add(Calendar.MINUTE, -10);
        Date iatDate = signTime.getTime();
        // 计算过期时间（expiresDate）
        Calendar nowTime = Calendar.getInstance();
        nowTime.add(calendarField, calendarInterval);
        Date expiresDate = nowTime.getTime();

        // 创建JWT的头部信息，包括加密算法和类型
        Map<String, Object> map = new HashMap<>();
        map.put("alg", "HS256");  // 使用HS256算法加密
        map.put("typ", "JWT");  // 类型为JWT

        // 构建JWT Token
        String token = JWT.create().withHeader(map) // 设置头部header信息
                .withClaim("iss", "Service") // 设置 issuer（签发者）
                .withClaim("aud", "APP") // 设置 audience（接收者）
                .withClaim("user_id", user_id) // 设置自定义的用户ID
                .withIssuedAt(iatDate) // 设置签发时间
                .withExpiresAt(expiresDate) // 设置过期时间
                .sign(Algorithm.HMAC256(SECRET)); // 使用指定的密钥进行签名
        return token;
    }

    /**
     * 解密Token
     *
     * @param token
     * @return
     * @throws Exception
     */
    public static Map<String, Claim> verifyToken(String token) {
        DecodedJWT jwt = null;
        try {
            JWTVerifier verifier = JWT.require(Algorithm.HMAC256(SECRET)).build();
            jwt = verifier.verify(token);
        } catch (Exception e) {
            // e.printStackTrace();
            // token 校验失败, 抛出Token验证非法异常
        }
        return jwt.getClaims();
    }

    /**
     * 根据Token获取user_id
     *
     * @param token
     * @return user_id
     */
    public static String getAppUID(String token) {
        Map<String, Claim> claims = verifyToken(token);
        Claim user_id_claim = claims.get("user_id");
        if (null == user_id_claim || StringUtils.isEmpty(user_id_claim.asString())) {
            // token 校验失败, 抛出Token验证非法异常
        }
        return user_id_claim.asString();
    }

    public static String getToken(){
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if(attributes == null){
            return null;
        }
        HttpServletRequest request = attributes.getRequest();
        Map<String, Object> result = new HashMap<String, Object>();
        return request.getHeader("token");
    }

    /**
     * 根据token获取用户id
     * @param token token信息
     * @return
     */
    public static String getUserId(String token){
        // 获取 token 中的 userid 和 redis中匹对
        String userId = "";
        try {
            userId = JwtUtil.getAppUID(token).split("-")[0];
            if(null==userId || "".equals(userId)){
                return "";
            }else if(userId.indexOf("-")>0){
                userId = userId.substring(0,userId.indexOf("-"));
            }
        } catch (Exception e){
            return "";
        }
        return userId;
    }


    /*---------------------------------------网盘项目使用--------------------------------*/
    public static final Long TWO_LONG = 2L;

    /**
     * 秘钥
     */
    private final static String JWT_PRIVATE_KEY = "0CB16040A41140E48F2F93A7BE222C46";

    /**
     * 刷新时间
     */
    private final static String RENEWAL_TIME = "RENEWAL_TIME";

    /**
     * 生成token
     *
     * @param subject
     * @param claimKey
     * @param claimValue
     * @param expire
     * @return
     */
    public static String generateToken(String subject, String claimKey, Object claimValue, Long expire) {
        String token = Jwts.builder()
                .setSubject(subject)
                .claim(claimKey, claimValue)
                .claim(RENEWAL_TIME, new Date(System.currentTimeMillis() + expire / TWO_LONG))
                .setExpiration(new Date(System.currentTimeMillis() + expire))
                .signWith(SignatureAlgorithm.HS256, JWT_PRIVATE_KEY)
                .compact();
        return token;
    }

    /**
     * 解析token
     *
     * @param token
     * @return
     */
    public static Object analyzeToken(String token, String claimKey) {
        if (org.apache.commons.lang3.StringUtils.isBlank(token)) {
            return null;
        }
        try {
            Claims claims = Jwts.parser()
                    .setSigningKey(JWT_PRIVATE_KEY)
                    .parseClaimsJws(token)
                    .getBody();
            return claims.get(claimKey);
        } catch (Exception e) {
            return null;
        }
    }


}

