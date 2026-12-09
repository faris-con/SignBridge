# -*- coding: utf-8 -*-
"""
الخطوة 3: تحويل model.p (بتاع بايثون) إلى hand_forest.bin (اللي التطبيق بيقراه).

التطبيق مش بيعرف يفتح pickle، فبنحول الشجر لملف أرقام بسيط:
  - لكل عقدة: رقم الخاصية، الحد (threshold)، الابن الشمال، الابن اليمين
  - لكل ورقة: احتمالات الحروف الـ28
وبعد التحويل بنعيد التوقع بـ Python ونقارنه بالأصلي، ولازم يطلع 0 اختلاف.

شغّله كده:   python export_model.py
"""
import pickle
import struct

import numpy as np

MODEL_FILE = 'model.p'
OUT_FILE = 'hand_forest.bin'

MAGIC = 0x53424631  # "SBF1"

model = pickle.load(open(MODEL_FILE, 'rb'))['model']
trees = [e.tree_ for e in model.estimators_]
classes = [str(c) for c in model.classes_]
n_classes = len(classes)
n_features = int(model.n_features_in_)

feature = []      # int8  (-1 = ورقة)
threshold = []    # float32
left = []         # int32
right = []        # int32
value_offset = [] # int32
values = []       # float32  (احتمالات كل ورقة)
roots = []

for tree in trees:
    base = len(feature)
    roots.append(base)

    children_left = tree.children_left
    children_right = tree.children_right
    node_feature = tree.feature
    node_threshold = tree.threshold
    node_value = tree.value

    for i in range(tree.node_count):
        is_leaf = children_left[i] == -1
        feature.append(-1 if is_leaf else int(node_feature[i]))
        threshold.append(0.0 if is_leaf else float(node_threshold[i]))
        left.append(-1 if is_leaf else base + int(children_left[i]))
        right.append(-1 if is_leaf else base + int(children_right[i]))

        if is_leaf:
            probs = node_value[i][0].astype(np.float64)
            total = probs.sum()
            if total > 0:
                probs = probs / total
            value_offset.append(len(values))
            values.extend(probs.astype(np.float32).tolist())
        else:
            value_offset.append(-1)

node_count = len(feature)
value_count = len(values)

out = bytearray()
out += struct.pack('>iii', MAGIC, 1, n_classes)
out += struct.pack('>ii', n_features, len(trees))
for name in classes:
    raw = name.encode('utf-8')
    out += struct.pack('>H', len(raw)) + raw
out += struct.pack('>iii', node_count, value_count, len(trees))
out += struct.pack('>%db' % node_count, *feature)
out += struct.pack('>%df' % node_count, *threshold)
out += struct.pack('>%di' % node_count, *left)
out += struct.pack('>%di' % node_count, *right)
out += struct.pack('>%di' % node_count, *value_offset)
out += struct.pack('>%df' % value_count, *values)
out += struct.pack('>%di' % len(roots), *roots)

open(OUT_FILE, 'wb').write(bytes(out))
print('Trees: %d | Nodes: %d | Classes: %d' % (len(trees), node_count, n_classes))
print('Saved %s (%.1f MB)' % (OUT_FILE, len(out) / 1024 / 1024))

# ---------- تأكيد إن الملف الجديد بيطلع نفس توقعات sklearn ----------
def predict_with_exported_file(x):
    proba = np.zeros(n_classes)
    for root in roots:
        node = root
        while feature[node] >= 0:
            node = left[node] if x[feature[node]] <= threshold[node] else right[node]
        off = value_offset[node]
        proba += values[off:off + n_classes]
    proba /= len(roots)
    return classes[int(proba.argmax())]

data_dict = pickle.load(open('data.pickle', 'rb'))
x_all = np.asarray(data_dict['data'], dtype=np.float32)
y_all = np.asarray(data_dict['labels'])
keep = y_all != 'nothing'
x_all = x_all[keep]

sample = x_all[:2000]
sk = model.predict(sample.astype(np.float64))
mine = [predict_with_exported_file(row) for row in sample]
mismatch = sum(1 for a, b in zip(sk, mine) if str(a) != b)
print('Parity check on %d samples: %d mismatches' % (len(sample), mismatch))
