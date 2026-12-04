# Photo Send Switch / 写真送信スイッチ

Send only the photos you take **while the switch is on** to your PC.
Photos taken while it is off are never sent, even after you turn it on again.

**スイッチがオンの間に撮った写真だけ**を PC に送る Android アプリです．
オフの間に撮った写真は，あとでオンにしても送られません．

[English](#english) / [日本語](#日本語)

## English

### How it works
```
Camera folder → (this app copies) → PhotoSend folder → Syncthing → PC
```
The app does not use the network to send anything. It copies photos into `PhotoSend` on the phone, and you sync that folder with a tool such as [Syncthing](https://syncthing.net/).

### Requirements and limits
- Android 11 or later. No iPhone version.
- Tested only on a Galaxy S25 so far, and this generic version has had limited testing. Other devices are untested.
- Photos only (jpg, jpeg, heic, dng). No videos.
- Needs the "All files access" permission to read the camera folder and write `PhotoSend`.
- Provided as is, without warranty.

### Setup
1. Install the APK from [Releases](../../releases) and allow "All files access".
2. If your camera saves somewhere other than `DCIM/Camera`, choose the folder in the app.
3. Install Syncthing on the PC and a Syncthing app on the phone (for example Syncthing-Fork).
4. Share the phone's `PhotoSend` folder as **Send Only**, and receive it on the PC as **Receive Only**.
5. Turn the switch on, in the app or from the Quick Settings tile.

### Deleting copies
By default the copies stay in `PhotoSend`. You can have them deleted 1 or 7 days after the phone is first on an unmetered network. Your original photos are never touched.

**Warning:** Syncthing passes deletions on, so the photos on the PC would be deleted too. Before enabling this, open the PC's Syncthing and set Actions → Advanced → Folders → (your folder) → **Ignore Delete**. This is an advanced Syncthing option, so test it with a photo you can lose. The app cannot check that a copy has reached the PC before deleting it.

### PC viewer (Windows, optional)
Run `pc/PhotoViewer.bat`, choose the receiving folder once, and the window shows each new photo as it arrives. HEIC is not displayed. To choose another folder, delete `pc/folder.txt`.

### Build
```
./gradlew testDebugUnitTest assembleDebug
```
JDK 17 or later and Android SDK 36 are required.

## 日本語

### しくみ
```
カメラの保存先 → (このアプリがコピー) → PhotoSend フォルダ → Syncthing → PC
```
アプリ自体は，通信して何かを送ることはしません．スマホ内の `PhotoSend` に写真をコピーするので，そのフォルダを [Syncthing](https://syncthing.net/) などで同期します．

### 動作条件と制限
- Android 11 以降．iPhone 版はありません．
- 実機で試したのは Galaxy S25 だけで，この汎用版の確認はまだ限られています．ほかの機種は未確認です．
- 写真だけが対象です(jpg，jpeg，heic，dng)．動画は送りません．
- カメラの保存先を読み，`PhotoSend` に書くために，「すべてのファイルへのアクセス」の許可が必要です．
- 無保証です．

### 使い方
1. [Releases](../../releases) の APK を入れて，「すべてのファイルへのアクセス」を許可します．
2. カメラの保存先が `DCIM/Camera` でない場合は，アプリで選びます．
3. PC に Syncthing を，スマホに Syncthing のアプリ(Syncthing-Fork など)を入れます．
4. スマホの `PhotoSend` を**送信のみ**で共有し，PC では**受信のみ**で受け取ります．
5. アプリかクイック設定のボタンで，スイッチをオンにします．

### コピーの削除
初期設定では，コピーは `PhotoSend` に残ります．スマホが従量制でないネットワークにつながってから，1日後か7日後に消す設定もできます．元の写真には触れません．

**注意:** Syncthing は削除も同期するので，そのままでは PC の写真も消えます．有効にする前に，PC の Syncthing で「操作」→「高度な設定」→「フォルダー」→(対象のフォルダー)→ **Ignore Delete** を有効にしてください．上級者向けの設定なので，消えてもよい写真で先に試してください．コピーが PC に届いたかどうかは，アプリでは確認できません．

### PC の表示アプリ(Windows，任意)
`pc/PhotoViewer.bat` を実行し，最初に受け取るフォルダを選びます．写真が届くたびに表示が入れ替わります．HEIC は表示できません．フォルダを選び直すには，`pc/folder.txt` を削除します．

### ビルド
```
./gradlew testDebugUnitTest assembleDebug
```
JDK 17 以降と Android SDK 36 が必要です．

## License
MIT
