import os
import tensorflow as tf
from tensorflow.keras import layers, models
from tensorflow.keras.applications import MobileNetV2
from tensorflow.keras.preprocessing.image import ImageDataGenerator

TARGET_CLASSES = ["bone", "brain", "breast", "chest", "skin"]
IMAGE_SIZE = (224, 224)
BATCH_SIZE = 32
EPOCHS = 5

def train_model(train_dir=r"E:\NeuroClean_AI\datasets\BodyPart_Dataset\train", val_dir=r"E:\NeuroClean_AI\datasets\BodyPart_Dataset\val_split", output_dir="tools/bodypart_training/output"):
    os.makedirs(output_dir, exist_ok=True)
    print("=" * 80)
    print("NEUROCLEAN BODYPART CLASSIFIER TRAINING PIPELINE")
    print("=" * 80)

    # ImageDataGenerator expecting raw Float32 inputs [0, 255] or scaling
    train_datagen = ImageDataGenerator(
        validation_split=0.2,
        rotation_range=15,
        width_shift_range=0.1,
        height_shift_range=0.1,
        horizontal_flip=True
    )

    print(f"Loading training images from: {train_dir}")
    train_generator = train_datagen.flow_from_directory(
        train_dir,
        target_size=IMAGE_SIZE,
        batch_size=BATCH_SIZE,
        class_mode='categorical',
        classes=TARGET_CLASSES,
        subset='training'
    )

    val_generator = train_datagen.flow_from_directory(
        train_dir,
        target_size=IMAGE_SIZE,
        batch_size=BATCH_SIZE,
        class_mode='categorical',
        classes=TARGET_CLASSES,
        subset='validation'
    )

    print(f"\nClass Indices from ImageDataGenerator: {train_generator.class_indices}")

    # Build Transfer Learning Model with MobileNetV2 base
    base_model = MobileNetV2(input_shape=(224, 224, 3), include_top=False, weights='imagenet')
    base_model.trainable = False

    model = models.Sequential([
        layers.Input(shape=(224, 224, 3)),
        base_model,
        layers.GlobalAveragePooling2D(),
        layers.Dropout(0.2),
        layers.Dense(128, activation='relu'),
        layers.Dense(len(TARGET_CLASSES), activation='softmax')
    ])

    model.compile(
        optimizer=tf.keras.optimizers.Adam(learning_rate=1e-3),
        loss='categorical_crossentropy',
        metrics=['accuracy']
    )

    model.summary()

    print("\nStarting model training...")
    history = model.fit(
        train_generator,
        epochs=EPOCHS,
        validation_data=val_generator
    )

    model_path = os.path.join(output_dir, "bodypart_model.keras")
    model.save(model_path)
    print(f"\n[SUCCESS] Model saved to {model_path}")

if __name__ == "__main__":
    train_model()
