plugins{id("com.android.application")}
android{namespace="com.gyan.sora";compileSdk=36
 defaultConfig{applicationId="com.gyan.sora";minSdk=24;targetSdk=34;versionCode=10;versionName="3.4.1"}
 signingConfigs{create("release"){val ks=System.getenv("SORA_KEYSTORE_FILE");if(!ks.isNullOrBlank()){storeFile=file(ks);storePassword=System.getenv("SORA_KEYSTORE_PASSWORD");keyAlias=System.getenv("SORA_KEY_ALIAS");keyPassword=System.getenv("SORA_KEY_PASSWORD")}}}
 buildTypes{release{isMinifyEnabled=false;isShrinkResources=false;proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"),"proguard-rules.pro");signingConfig=if(System.getenv("SORA_KEYSTORE_FILE").isNullOrBlank())signingConfigs.getByName("debug")else signingConfigs.getByName("release")}}
 androidResources{noCompress+="mp4"}
 compileOptions{sourceCompatibility=JavaVersion.VERSION_17;targetCompatibility=JavaVersion.VERSION_17}}
dependencies{implementation("com.squareup.okhttp3:okhttp:4.12.0");implementation("com.google.zxing:core:3.5.3")}
