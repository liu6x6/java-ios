## java-idb
A java version libimobiledevice tools.
the target is to replace the old C-libimobiledevice, 
and support the iOS17 & iOS18



## TBD
* add more tools
    * add document (download agent wda logs)
    * location
    * crashreport  | tree
    * lockdown (set get value)
    * utils tools?
    * enable voice over?
    * mount image

## iOS 17+ need create tunnel first
* XPC for iOS16+ devices
  * add parameters useXPC = true
* use ios17-server
```bash
sudo java -jar ios17-server-jar-with-dependencies.jar
```
* use py3 client
```bash
sudo pymobiledevice3 remote tunneld
```
* use go-ios 
```bash
sudo ./go-ios2 tunnel start
```

## use examples
* use alias to make it simple
```
alias idb="java -jar java-idb-jar-with-dependencies.jar"
```
* use help for each command

* list devices
```
java -jar  java-idb-jar-with-dependencies.jar devices
idb devices
```
* deviceinfo 
```
java -jar java-idb-jar-with-dependencies.jar deviceinfo -u 00008110-001209113410401E -s
idb deviceinfo -u 00008110-001209113410401E
```
* screenshot
```
java -jar  java-idb-jar-with-dependencies.jar screenshot
idb screenshot
```

* app 
  * -l --list: list installed apps
  * -i ipaPath: install ipa
  * -L bundleId: launch app
  * -k pid or bundleId: kill app
  * -g bundleId: get pid for app
```
java -jar java-idb-jar-with-dependencies.jar deviceinfo -u $uuid --list
idb -l 
idb -i /path/ipa
idb -L bundlieId 
```

* ps  list all process running on the devices

```bash
idb ps
```
