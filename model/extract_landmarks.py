# -*- coding: utf-8 -*-
"""
الخطوة 1: استخراج نقاط اليد من صورك.

بيقرأ كل صورة في مجلد الحروف، ويطلع منها 21 نقطة يد بـ MediaPipe،
وبعدين يحولهم لـ 42 رقم (x و y لكل نقطة) ويحفظهم في data.pickle.

شغّله كده:   python extract_landmarks.py
"""
import os
import pickle

import cv2
import mediapipe as mp

# مكان الصور (شوف README لشكل الفولدرات)
DATA_DIR = 'asl_alphabet_train/asl_alphabet_train'
MODEL_TASK = 'hand_landmarker.task'
OUT_FILE = 'data.pickle'
MAX_PER_CLASS = 400        # كام صورة ناخد من كل حرف (قللها لو الديسك صغير)

BaseOptions = mp.tasks.BaseOptions
HandLandmarker = mp.tasks.vision.HandLandmarker
HandLandmarkerOptions = mp.tasks.vision.HandLandmarkerOptions
VisionRunningMode = mp.tasks.vision.RunningMode

options = HandLandmarkerOptions(
    base_options=BaseOptions(model_asset_path=MODEL_TASK),
    running_mode=VisionRunningMode.IMAGE,
    num_hands=1,
    min_hand_detection_confidence=0.3,
    min_hand_presence_confidence=0.3,
)

data = []      # كل عنصر: 42 رقم
labels = []    # كل عنصر: اسم الحرف


def features_from_landmarks(hand_landmarks):
    """21 نقطة -> 42 رقم، بنفس الطريقة اللي التطبيق بيستخدمها بالظبط."""
    xs = [lm.x for lm in hand_landmarks]
    ys = [lm.y for lm in hand_landmarks]

    min_x, max_x = min(xs), max(xs)
    min_y, max_y = min(ys), max(ys)
    range_x = (max_x - min_x) if (max_x - min_x) > 0 else 1.0
    range_y = (max_y - min_y) if (max_y - min_y) > 0 else 1.0

    out = []
    for lm in hand_landmarks:
        out.append((lm.x - min_x) / range_x)
        out.append((lm.y - min_y) / range_y)
    return out


with HandLandmarker.create_from_options(options) as landmarker:
    for class_name in sorted(os.listdir(DATA_DIR)):
        class_dir = os.path.join(DATA_DIR, class_name)
        if not os.path.isdir(class_dir):
            continue

        files = sorted(os.listdir(class_dir))[:MAX_PER_CLASS]
        print('Processing class: %s (%d images)' % (class_name, len(files)))

        for file_name in files:
            path = os.path.join(class_dir, file_name)
            image = cv2.imread(path)
            if image is None:
                continue

            rgb = cv2.cvtColor(image, cv2.COLOR_BGR2RGB)
            mp_image = mp.Image(image_format=mp.ImageFormat.SRGB, data=rgb)
            result = landmarker.detect(mp_image)

            if result.hand_landmarks:
                hand = result.hand_landmarks[0]
                data.append(features_from_landmarks(hand))
                labels.append(class_name)

        print('  done, total samples so far: %d' % len(data))

print('\nTotal samples: %d' % len(data))
print('Total classes: %d' % len(set(labels)))

with open(OUT_FILE, 'wb') as f:
    pickle.dump({'data': data, 'labels': labels}, f)
print('Saved to ' + OUT_FILE)
