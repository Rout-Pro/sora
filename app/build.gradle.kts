plugins{id("com.android.application")}
android{namespace="com.gyan.sora";compileSdk=34
 defaultConfig{applicationId="com.gyan.sora";minSdk=26;targetSdk=34;versionCode=3;versionName="2.0.0"}
 signingConfigs{create("release"){val ks=System.getenv("SORA_KEYSTORE_FILE");if(!ks.isNullOrBlank()){storeFile=file(ks);storePassword=System.getenv("SORA_KEYSTORE_PASSWORD");keyAlias=System.getenv("SORA_KEY_ALIAS");keyPassword=System.getenv("SORA_KEY_PASSWORD")}}}
 buildTypes{release{isMinifyEnabled=true;isShrinkResources=true;proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"),"proguard-rules.pro");signingConfig=if(System.getenv("SORA_KEYSTORE_FILE").isNullOrBlank())signingConfigs.getByName("debug")else signingConfigs.getByName("release")}}
 compileOptions{sourceCompatibility=JavaVersion.VERSION_17;targetCompatibility=JavaVersion.VERSION_17}}
dependencies{}
