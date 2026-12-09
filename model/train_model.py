# -*- coding: utf-8 -*-
"""
الخطوة 2: تدريب الموديل وتقييمه.

بيقرأ data.pickle، يقسمه تدريب/اختبار، يدرّب RandomForest،
ويطبع الدقة وتقرير لكل حرف ومصفوفة الالتباس.

شغّله كده:   python train_model.py
"""
import pickle

import numpy as np
from sklearn.ensemble import RandomForestClassifier
from sklearn.metrics import accuracy_score, classification_report, confusion_matrix
from sklearn.model_selection import train_test_split

# ---------- 1) البيانات ----------
data_dict = pickle.load(open('data.pickle', 'rb'))
data = np.asarray(data_dict['data'])        # (عدد العينات, 42)
labels = np.asarray(data_dict['labels'])    # (عدد العينات,)

# نشيل الحروف اللي عينتها أقل من 5 (زي "nothing" اللي فيها صورة واحدة)
unique_labels, counts = np.unique(labels, return_counts=True)
valid_classes = unique_labels[counts >= 5]
mask = np.isin(labels, valid_classes)
data, labels = data[mask], labels[mask]

print('عدد العينات:', len(data))
print('عدد الحروف:', len(valid_classes))
print('عدد الأرقام في كل عينة:', data.shape[1])

# ---------- 2) تقسيم تدريب / اختبار ----------
# 80% تدريب و20% اختبار. الاختبار عمره ما يشوفه الموديل أثناء التدريب.
x_train, x_test, y_train, y_test = train_test_split(
    data, labels, test_size=0.2, shuffle=True, stratify=labels, random_state=42)

print('عينات التدريب:', len(x_train), '| عينات الاختبار:', len(x_test))

# ---------- 3) التدريب ----------
# 100 شجرة قرار. كل شجرة بتشوف جزء من البيانات وبعدين بيصوتوا مع بعض.
model = RandomForestClassifier(n_estimators=100, random_state=42)
model.fit(x_train, y_train)

# ---------- 4) التقييم ----------
y_pred = model.predict(x_test)

acc = accuracy_score(y_test, y_pred)
print('\n=== الدقة الكلية (Accuracy) ===')
print('%.2f%%' % (acc * 100))

print('\n=== لكل حرف: precision / recall / f1 ===')
print(classification_report(y_test, y_pred, digits=3))

print('=== مصفوفة الالتباس (Confusion matrix) ===')
# الصفوف = الحرف الحقيقي، الأعمدة = اللي الموديل توقعه
cm = confusion_matrix(y_test, y_pred, labels=model.classes_)
print('      ' + ' '.join('%4s' % c for c in model.classes_))
for name, row in zip(model.classes_, cm):
    print('%5s ' % name + ' '.join('%4d' % v for v in row))

print('\n=== أكتر 10 أخطاء ===')
errors = []
for i, true_name in enumerate(model.classes_):
    for j, pred_name in enumerate(model.classes_):
        if i != j and cm[i][j] > 0:
            errors.append((int(cm[i][j]), true_name, pred_name))
errors.sort(reverse=True)
for n, true_name, pred_name in errors[:10]:
    print('%s اتقال %s: %d مرة' % (true_name, pred_name, n))

# ---------- 5) الحفظ ----------
with open('model.p', 'wb') as f:
    pickle.dump({'model': model}, f)
print('\nتم حفظ الموديل في model.p')
