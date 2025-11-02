package com.storycraft.config;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;

@Slf4j
public class PromConfig {

    private static final JSONObject json;
    private static final String P = """
            
            {
              "画面风格": [
                {
                  "key": "电影感",
                  "value": "电影感，照片级真实，超详细五官，皮肤纹理，自然光影，街头纪实，富士胶片质感"
                },
                {
                  "key": "写实",
                  "value": "写真风，质感光照，白光打光，自然光线，质感十足，摄影风格"
                },
                {
                  "key": "古风动漫",
                  "value": "二次元三维渲染，超高清8K分辨率，意境，光影交错，光影对比强烈，光影斑斓，气质，oc渲染，二次元，细腻厚涂，二次元氛围感，动漫风格，cg"
                },
                {
                  "key": "古风版画",
                  "value": "国风油画，岩彩板画，锦瑟无端五十弦，一弦一柱思华年，若非群玉山头见，会向瑶台月下逢。古风意境，冷色系，朦胧，迷幻，弥散渐变，层次感，梦幻，超现实主义美学，空灵，如梦似幻，近景，极致写实油画。明暗对比强烈，偏冷色系，CG"
                },
                {
                  "key": "古风写真",
                  "value": "中式古典，写真，质感光照，自然光线，质感十足，真人写真，华丽古风，色彩饱满有层次，氛围感，情绪感，中近景，中式梦核，朦胧"
                },
                {
                  "key": "油画风格",
                  "value": "古典油画质感，厚重笔触，伦勃朗光，深色背景，华丽服饰，巴洛克风格"
                },
                {
                  "key": "水彩/水墨风格",
                  "value": "水墨丹青，写意山水，水彩晕染，留白，淡雅色调，烟雨朦胧"
                },
                {
                  "key": "赛博朋克",
                  "value": "赛博朋克都市，霓虹灯光，雨夜街道，全息广告，机械义肢，未来感，东京 2080"
                },
                {
                  "key": "奇幻风格",
                  "value": "奇幻森林，发光植物，漂浮岛屿，魔法光束，史诗感，指环王风格"
                },
                {
                  "key": "蒸汽朋克",
                  "value": "蒸汽朋克，齿轮机械，黄铜与皮革，维多利亚时代服饰，飞空艇"
                },
                {
                  "key": "吉卜力动画",
                  "value": "吉卜力工作室风格，手绘动画，梦幻乡村，蓝天白云，可爱角色"
                },
                {
                  "key": "怀旧日漫",
                  "value": "80 年代日漫，千禧年，怀旧日漫，昭和风，北条司风格，城市猎人风格，赛璐璐，都市女郎，手绘感， city pop"
                },
                {
                  "key": "新海诚动画",
                  "value": "新海诚风格，照片级真实背景，高对比度，绚丽光影，天空细节，青春感伤"
                },
                {
                  "key": "复古/胶片",
                  "value": "VHS录像带质感，模拟信号干扰，低保真，80年代复古，胶片颗粒，怀旧色调"
                }
              ],
              "画面类型": [
                {
                  "key": "空镜/背景",
                  "value": "广角镜头，连绵的山脉，清晨的雾气，无人机拍摄，史诗感背景"
                },
                {
                  "key": "大远景",
                  "value": "大远景，孤独的旅人行走在沙漠中，夕阳下的剪影"
                },
                {
                  "key": "全景",
                  "value": "全景"
                },
                {
                  "key": "中景",
                  "value": "中景"
                },
                {
                  "key": "近景",
                  "value": "近景，特写"
                },
                {
                  "key": "特写",
                  "value": "极端特写"
                },
                {
                  "key": "主观视角",
                  "value": "主观视角，手持镜头"
                }
              ]
            }
            """;


    static {
        json = JSON.parseObject(P);
    }

    public static String getStr(String k1, String k2) {
        try {
            log.info("getStr: {} {}", k1, k2);
            String strE = getStrE(k1, k2);
            log.info("getStrE: {}", strE);
            return strE;
        } catch (Exception e) {

            log.error("getStrE 出错: {} {}", k1, k2, e);
            return "";
        }
    }

    private static String getStrE(String k1, String k2) {
        JSONArray jsonArray = json.getJSONArray(k1);

        if (CollectionUtils.isEmpty(jsonArray)) {
            return "";
        }

        for (int i = 0; i < jsonArray.size(); i++) {
            JSONObject jsonObject = jsonArray.getJSONObject(i);
            if (jsonObject.getString("key").equals(k2)) {
                return jsonObject.getString("value");
            }
        }
        return "";
    }


}
