// build each HFSfxWorld def one at a time to find the failing one
var names = [
        \cityDay, \cityNight, \marketCrowd, \officeAmb, \swampNight,
        \avalancheEvt, \earthquakeTex, \volcanoRumble, \tornadoTex,
        \rainWindow, \rainMetalRoof, \rainForest, \torch, \campfire, \bonfire,
        \helicopterTex, \trainPassTex, \jackhammerBurst, \powerDrill, \bubblesTex,
        \doorCreak, \doorSlam, \doorMetal, \doorElevator, \airlockEvt,
        \matchStrike, \sprayCan, \cameraShutter, \pageFlip, \coinDrop,
        \cashRegister, \phoneRing, \doorbell, \clockChime, \windChime,
        \iceCrack, \glassClink, \swordUnsheathe, \crowdGaspEvt,
        \step, \hoof, \carPass, \railSqueal, \rumbleSweep,
        \applauseTex, \cheerTex, \whistle
];
names.do { |n|
        ("TRY " ++ n).postln;
        HFSfxWorld.perform(n);
        ("  OK " ++ n).postln;
};
"ALL-DEFS-OK".postln;
0.exit;
